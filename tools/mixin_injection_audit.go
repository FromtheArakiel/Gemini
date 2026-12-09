package main

import (
	"encoding/json"
	"errors"
	"flag"
	"fmt"
	"os"
	"os/exec"
	"path/filepath"
	"regexp"
	"sort"
	"strings"
	"sync"
)

type classInfo struct {
	fields  map[string]bool
	methods map[string]map[string]bool
	raw     string
}

type inspector struct {
	root string
	jar  string
	mu   sync.Mutex
	info map[string]*classInfo
	code map[string]string
}

type mixinTargets struct {
	groups [][]string
}

type stringList []string

func (values *stringList) String() string {
	return strings.Join(*values, ",")
}

func (values *stringList) Set(value string) error {
	if value == "" {
		return errors.New("module name cannot be empty")
	}
	*values = append(*values, value)
	return nil
}

type injection struct {
	annotation string
	handler    string
	methods    []string
	at         string
	target     string
	constants  []string
}

func runMixinAudit(root string, args []string) error {
	flags := flag.NewFlagSet("mixin-audit", flag.ContinueOnError)
	verbose := flags.Bool("verbose", false, "print every checked Mixin")
	var requested stringList
	flags.Var(&requested, "module", "audit one Gemini module; repeat for multiple modules")
	var excluded stringList
	flags.Var(&excluded, "exclude", "exclude one Gemini module; repeat for multiple modules")
	if err := flags.Parse(args); err != nil {
		return err
	}
	requested = append(requested, flags.Args()...)
	jar, err := findMappedJar(root)
	if err != nil {
		return err
	}
	checker := &inspector{
		root: root,
		jar:  jar,
		info: make(map[string]*classInfo),
		code: make(map[string]string),
	}
	var errorsFound []string
	modules, err := geminiModules(root, requested, excluded)
	if err != nil {
		return err
	}
	checked := 0
	for _, module := range modules {
		err := filepath.WalkDir(filepath.Join(module, "src", "main", "java"), func(path string, entry os.DirEntry, walkErr error) error {
			if walkErr != nil {
				return walkErr
			}
			if entry.IsDir() || !strings.HasSuffix(entry.Name(), ".java") {
				return nil
			}
			data, readErr := os.ReadFile(path)
			if readErr != nil {
				return readErr
			}
			source := string(data)
			if !strings.Contains(source, "@Mixin(") {
				return nil
			}
			checked++
			relative, _ := filepath.Rel(root, path)
			groups := parseMixinTargets(source)
			if len(groups) == 0 {
				errorsFound = append(errorsFound, relative+": cannot parse @Mixin target")
				return nil
			}
			primary := groups[0]
			foundTargets := existingClasses(checker, primary)
			if len(foundTargets) == 0 {
				errorsFound = append(errorsFound, relative+": targets not found: "+strings.Join(primary, ", "))
				return nil
			}
			for _, field := range parseShadowFields(source) {
				if !anyClassField(checker, foundTargets, field) {
					errorsFound = append(errorsFound,
						fmt.Sprintf("%s: @Shadow field %s is not declared by target", relative, field))
				}
			}
			allTargets := make([]string, 0)
			for _, group := range groups {
				allTargets = append(allTargets, existingClasses(checker, group)...)
			}
			for _, accessor := range parseAccessors(source) {
				valid := false
				for _, target := range allTargets {
					info := checker.class(target)
					if info == nil {
						continue
					}
					if accessor[0] == "field" {
						valid = valid || info.fields[accessor[1]]
					} else {
						valid = valid || len(info.methods[accessor[1]]) > 0
					}
				}
				if !valid {
					errorsFound = append(errorsFound,
						fmt.Sprintf("%s: @%s %s is not declared by target",
							relative, strings.Title(accessor[0]), accessor[1]))
				}
			}
			for _, inject := range parseInjections(source) {
				if len(inject.methods) == 0 {
					errorsFound = append(errorsFound,
						fmt.Sprintf("%s: @%s on %s has no method selector", relative, inject.annotation, inject.handler))
					continue
				}
				for _, selector := range inject.methods {
					name, descriptor := splitSelector(selector)
					candidates := methodCandidates(checker, foundTargets, name, descriptor)
					if len(candidates) == 0 {
						errorsFound = append(errorsFound,
							fmt.Sprintf("%s: @%s selector %s is not declared by target %s",
								relative, inject.annotation, selector, strings.Join(foundTargets, ", ")))
						continue
					}
					if inject.at == "INVOKE" || inject.at == "FIELD" ||
						inject.at == "NEW" || inject.at == "CONSTANT" {
						if inject.target == "" {
							errorsFound = append(errorsFound,
								fmt.Sprintf("%s: @%s at %s has no target", relative, inject.annotation, inject.at))
						}
					}
					if inject.target != "" {
						valid := false
						for _, candidate := range candidates {
							code := checker.methodCode(candidate[0], candidate[1], candidate[2])
							if bytecodeContainsTarget(code, candidate[0], inject.target) {
								valid = true
								break
							}
						}
						if !valid {
							errorsFound = append(errorsFound,
								fmt.Sprintf("%s: @%s target %s not found in %s.%s",
									relative, inject.annotation, inject.target, candidates[0][0], name))
						}
					}
					for _, constant := range inject.constants {
						value := constantValue(constant)
						if value == "" {
							continue
						}
						valid := false
						for _, candidate := range candidates {
							code := checker.methodCode(candidate[0], candidate[1], candidate[2])
							if strings.Contains(normalizeFloatSuffix(code), value) {
								valid = true
								break
							}
						}
						if !valid {
							errorsFound = append(errorsFound,
								fmt.Sprintf("%s: @%s constant %s not found in %s.%s",
									relative, inject.annotation, value, candidates[0][0], name))
						}
					}
				}
			}
			if *verbose {
				fmt.Printf("checked %s -> %s\n", relative, strings.Join(foundTargets, ", "))
			}
			return nil
		})
		if err != nil && !errors.Is(err, os.ErrNotExist) {
			return err
		}
	}
	configErrors, err := auditMixinConfigs(root, modules)
	if err != nil {
		return err
	}
	errorsFound = append(errorsFound, configErrors...)
	for _, problem := range errorsFound {
		fmt.Fprintln(os.Stderr, "ERROR "+problem)
	}
	fmt.Printf("Mixin static audit: %d classes checked, %d errors\n", checked, len(errorsFound))
	if len(errorsFound) > 0 {
		return errors.New("mixin static audit failed")
	}
	return nil
}

func geminiModules(root string, requested []string, excluded []string) ([]string, error) {
	entries, err := os.ReadDir(root)
	if err != nil {
		return nil, err
	}
	known := make(map[string]string)
	for _, entry := range entries {
		if entry.IsDir() && strings.HasPrefix(entry.Name(), "Gemini") {
			known[entry.Name()] = filepath.Join(root, entry.Name())
		}
	}
	skip := make(map[string]bool)
	for _, name := range excluded {
		if _, exists := known[name]; !exists {
			return nil, fmt.Errorf("unknown excluded module %q", name)
		}
		skip[name] = true
	}
	var modules []string
	if len(requested) > 0 {
		for _, name := range requested {
			module, exists := known[name]
			if !exists {
				return nil, fmt.Errorf("unknown module %q", name)
			}
			if !skip[name] {
				modules = append(modules, module)
			}
		}
		return modules, nil
	}
	for _, entry := range entries {
		if !entry.IsDir() || !strings.HasPrefix(entry.Name(), "Gemini") || skip[entry.Name()] {
			continue
		}
		modules = append(modules, filepath.Join(root, entry.Name()))
	}
	return modules, nil
}

func findMappedJar(root string) (string, error) {
	pattern := filepath.Join(root, ".gradle", "loom-cache", "minecraftMaven",
		"net", "minecraft", "minecraft-merged-*", "*", "*.jar")
	matches, err := filepath.Glob(pattern)
	if err != nil || len(matches) == 0 {
		return "", errors.New("no mapped Minecraft JAR found")
	}
	sort.Slice(matches, func(i, j int) bool {
		left, _ := os.Stat(matches[i])
		right, _ := os.Stat(matches[j])
		return left.ModTime().After(right.ModTime())
	})
	return matches[0], nil
}

func (i *inspector) javap(className string, withCode bool) string {
	key := className
	if withCode {
		key += "#code"
	}
	i.mu.Lock()
	cached := ""
	if withCode {
		cached = i.code[key]
	} else if info := i.info[className]; info != nil {
		cached = info.raw
	}
	i.mu.Unlock()
	if cached != "" {
		return cached
	}
	args := []string{"-p", "-s"}
	if withCode {
		args = append(args, "-c")
	}
	args = append(args, "-classpath", i.jar, className)
	output, _ := exec.Command("javap", args...).Output()
	text := string(output)
	i.mu.Lock()
	if withCode {
		i.code[key] = text
	}
	i.mu.Unlock()
	return text
}

func (i *inspector) class(className string) *classInfo {
	i.mu.Lock()
	if cached, exists := i.info[className]; exists {
		i.mu.Unlock()
		return cached
	}
	i.mu.Unlock()
	raw := i.javap(className, false)
	if raw == "" {
		i.mu.Lock()
		i.info[className] = nil
		i.mu.Unlock()
		return nil
	}
	info := parseClassInfo(raw, className)
	i.mu.Lock()
	if existing, exists := i.info[className]; exists {
		i.mu.Unlock()
		return existing
	}
	i.info[className] = info
	i.mu.Unlock()
	return info
}

func (i *inspector) methodCode(className, name, descriptor string) string {
	raw := i.javap(className, true)
	lines := strings.Split(raw, "\n")
	decl := regexp.MustCompile(`^\s*(?:public|protected|private|static|final|abstract|synchronized|native|strictfp|\s)*[^;]+\([^;]*\)`)
	for index, line := range lines {
		if strings.TrimSpace(line) != "descriptor: "+descriptor {
			continue
		}
		header := index - 1
		for header >= 0 {
			trimmed := strings.TrimSpace(lines[header])
			if decl.MatchString(trimmed) && !regexp.MustCompile(`^\d+:`).MatchString(trimmed) {
				break
			}
			header--
		}
		if header < 0 {
			continue
		}
		prefix := strings.TrimSpace(strings.Split(lines[header], "(")[0])
		parts := strings.Fields(prefix)
		if len(parts) == 0 || parts[len(parts)-1] != name {
			continue
		}
		end := index + 1
		for end < len(lines) {
			candidate := strings.TrimSpace(lines[end])
			if end > index+1 && decl.MatchString(candidate) &&
				!regexp.MustCompile(`^\d+:`).MatchString(candidate) {
				break
			}
			end++
		}
		return strings.Join(lines[index:end], "\n")
	}
	return ""
}

func parseClassInfo(raw, className string) *classInfo {
	info := &classInfo{fields: make(map[string]bool), methods: make(map[string]map[string]bool), raw: raw}
	lines := strings.Split(raw, "\n")
	pendingKind := ""
	pendingName := ""
	simpleName := className
	if dot := strings.LastIndex(simpleName, "."); dot >= 0 {
		simpleName = simpleName[dot+1:]
	}
	if dollar := strings.LastIndex(simpleName, "$"); dollar >= 0 {
		simpleName = simpleName[dollar+1:]
	}
	for _, line := range lines {
		trimmed := strings.TrimSpace(line)
		if strings.HasPrefix(trimmed, "descriptor: ") {
			descriptor := strings.TrimPrefix(trimmed, "descriptor: ")
			switch pendingKind {
			case "field":
				info.fields[pendingName] = true
			case "method":
				if info.methods[pendingName] == nil {
					info.methods[pendingName] = make(map[string]bool)
				}
				info.methods[pendingName][descriptor] = true
			}
			pendingKind = ""
			pendingName = ""
			continue
		}
		if strings.HasSuffix(trimmed, ";") && strings.Contains(trimmed, "(") {
			prefix := strings.TrimSpace(strings.Split(trimmed, "(")[0])
			parts := strings.Fields(prefix)
			if len(parts) > 0 {
				name := parts[len(parts)-1]
				if name == className || strings.HasSuffix(name, "."+simpleName) || name == simpleName {
					name = "<init>"
				}
				pendingKind, pendingName = "method", name
			}
			continue
		}
		if strings.HasSuffix(trimmed, ";") && !strings.Contains(trimmed, " class ") &&
			!strings.Contains(trimmed, " interface ") {
			parts := strings.Fields(trimmed)
			if len(parts) > 0 {
				name := strings.TrimSuffix(parts[len(parts)-1], ";")
				pendingKind, pendingName = "field", name
			}
		}
	}
	return info
}

func parseMixinTargets(source string) [][]string {
	imports, wildcards := parseImports(source)
	pattern := regexp.MustCompile(`(?s)@Mixin\s*\((.*?)\)\s*(?:public\s+)?(?:abstract\s+)?(?:class|interface)`)
	var groups [][]string
	for _, match := range pattern.FindAllStringSubmatch(source, -1) {
		body := match[1]
		var rawTargets []string
		for _, target := range regexp.MustCompile(`targets\s*=\s*"([^"]+)"`).FindAllStringSubmatch(body, -1) {
			rawTargets = append(rawTargets, target[1])
		}
		if len(rawTargets) == 0 {
			body = regexp.MustCompile(`\w+\s*=\s*"[^"]*"`).ReplaceAllString(body, "")
			for _, token := range regexp.MustCompile(`[\w.$]+`).FindAllString(body, -1) {
				if token != "class" && token != "value" {
					rawTargets = append(rawTargets, token)
				}
			}
		}
		var targets []string
		for _, raw := range rawTargets {
			targets = append(targets, resolveTarget(raw, imports, wildcards))
		}
		if len(targets) > 0 {
			groups = append(groups, targets)
		}
	}
	return groups
}

func parseImports(source string) (map[string]string, []string) {
	imports := make(map[string]string)
	var wildcards []string
	for _, match := range regexp.MustCompile(`(?m)^import\s+(?:static\s+)?([\w.$]+);`).FindAllStringSubmatch(source, -1) {
		value := match[1]
		if strings.HasSuffix(value, ".*") {
			wildcards = append(wildcards, strings.TrimSuffix(value, ".*"))
			continue
		}
		parts := strings.Split(value, ".")
		imports[parts[len(parts)-1]] = value
	}
	return imports, wildcards
}

func resolveTarget(raw string, imports map[string]string, wildcards []string) string {
	raw = strings.TrimSuffix(strings.Trim(raw, `"`), ".class")
	raw = strings.ReplaceAll(raw, "/", ".")
	parts := strings.Split(raw, ".")
	if outer, exists := imports[parts[0]]; exists && len(parts) > 1 {
		return outer + "$" + strings.Join(parts[1:], "$")
	}
	if imports[raw] != "" {
		return imports[raw]
	}
	if !strings.Contains(raw, ".") {
		for _, wildcard := range wildcards {
			if strings.HasPrefix(wildcard, "net.minecraft.") {
				return wildcard + "." + raw
			}
		}
	}
	return raw
}

func parseShadowFields(source string) []string {
	pattern := regexp.MustCompile(`(?s)@Shadow(?:\([^)]*\))?\s*(?:@\w+(?:\([^)]*\))?\s*)*(?:[\w$.<>\[\]?]+\s+)+(\w+)\s*;`)
	var fields []string
	for _, match := range pattern.FindAllStringSubmatch(source, -1) {
		fields = append(fields, match[1])
	}
	return fields
}

func parseAccessors(source string) [][2]string {
	var result [][2]string
	accessor := regexp.MustCompile(`@Accessor(?:\("([^"]+)"\)|\s*\(\s*value\s*=\s*"([^"]+)"\s*\))?\s*[^;]+?\s+(\w+)\s*\(`)
	for _, match := range accessor.FindAllStringSubmatch(source, -1) {
		name := match[1]
		if name == "" {
			name = match[2]
		}
		if name == "" {
			name = match[3]
		}
		result = append(result, [2]string{"field", name})
	}
	invoker := regexp.MustCompile(`@Invoker(?:\("([^"]+)"\)|\s*\(\s*value\s*=\s*"([^"]+)"\s*\))?\s*[^;]+?\s+(\w+)\s*\(`)
	for _, match := range invoker.FindAllStringSubmatch(source, -1) {
		name := match[1]
		if name == "" {
			name = match[2]
		}
		if name == "" {
			name = match[3]
		}
		result = append(result, [2]string{"method", name})
	}
	return result
}

func parseInjections(source string) []injection {
	annotations := []string{
		"Inject", "Redirect", "ModifyArg", "ModifyArgs", "ModifyConstant",
		"ModifyExpressionValue", "ModifyReceiver", "ModifyReturnValue",
		"ModifyVariable", "WrapMethod", "WrapOperation",
	}
	pattern := regexp.MustCompile(`(?s)@(` + strings.Join(annotations, "|") +
		`)\s*\((.*?)\)\s*(?:private|protected|public)?\s*(?:static\s+)?[\w$<>\[\].?]+\s+(\w+)\s*\(`)
	var result []injection
	for _, match := range pattern.FindAllStringSubmatch(source, -1) {
		body := match[2]
		item := injection{annotation: match[1], handler: match[3]}
		for _, selector := range regexp.MustCompile(`\bmethod\s*=\s*(\{[^}]*\}|"[^"]*")`).FindAllStringSubmatch(body, -1) {
			for _, value := range regexp.MustCompile(`"([^"]+)"`).FindAllStringSubmatch(selector[1], -1) {
				item.methods = append(item.methods, value[1])
			}
		}
		if at := regexp.MustCompile(`\bvalue\s*=\s*"([A-Z_]+)"`).FindStringSubmatch(body); at != nil {
			item.at = at[1]
		} else if at := regexp.MustCompile(`@At\s*\(\s*"([A-Z_]+)"`).FindStringSubmatch(body); at != nil {
			item.at = at[1]
		}
		if target := regexp.MustCompile(`\btarget\s*=\s*"([^"]+)"`).FindStringSubmatch(body); target != nil {
			item.target = target[1]
		}
		for _, constant := range regexp.MustCompile(`(?s)@Constant\s*\(([^)]*)\)`).FindAllStringSubmatch(body, -1) {
			item.constants = append(item.constants, constant[1])
		}
		result = append(result, item)
	}
	return result
}

func splitSelector(selector string) (string, string) {
	index := strings.Index(selector, "(")
	if index < 0 {
		return selector, ""
	}
	return selector[:index], selector[index:]
}

func methodCandidates(checker *inspector, targets []string, name, descriptor string) [][3]string {
	var result [][3]string
	for _, target := range targets {
		info := checker.class(target)
		if info == nil {
			continue
		}
		for currentDescriptor := range info.methods[name] {
			if descriptor == "" || descriptor == currentDescriptor {
				result = append(result, [3]string{target, name, currentDescriptor})
			}
		}
	}
	sort.Slice(result, func(i, j int) bool { return result[i][2] < result[j][2] })
	return result
}

func bytecodeContainsTarget(code, targetClass, target string) bool {
	if !strings.HasPrefix(target, "L") {
		return strings.Contains(code, target)
	}
	separator := strings.Index(target, ";")
	if separator < 0 {
		return strings.Contains(code, target)
	}
	owner := target[1:separator]
	member := target[separator+1:]
	open := strings.Index(member, "(")
	if open < 0 {
		return strings.Contains(code, owner+"."+member)
	}
	name := member[:open]
	descriptor := member[open:]
	if strings.Contains(code, owner+"."+name+":"+descriptor) {
		return true
	}
	if owner == strings.ReplaceAll(targetClass, ".", "/") {
		pattern := regexp.MustCompile(`// (?:Method|InterfaceMethod) ` +
			regexp.QuoteMeta(name) + `:` + regexp.QuoteMeta(descriptor))
		return pattern.MatchString(code)
	}
	return false
}

func anyClassField(checker *inspector, targets []string, field string) bool {
	for _, target := range targets {
		if info := checker.class(target); info != nil && info.fields[field] {
			return true
		}
	}
	return false
}

func existingClasses(checker *inspector, targets []string) []string {
	var result []string
	for _, target := range targets {
		if checker.class(target) != nil || projectClassExists(checker.root, target) {
			result = append(result, target)
		}
	}
	return result
}

func projectClassExists(root, className string) bool {
	if !strings.HasPrefix(className, "dev.arakiel.gemini.") {
		return false
	}
	relative := filepath.FromSlash(strings.ReplaceAll(className, ".", "/")) + ".java"
	matches, err := filepath.Glob(filepath.Join(root, "Gemini*", "src", "main", "java", relative))
	return err == nil && len(matches) > 0
}

func constantValue(constant string) string {
	match := regexp.MustCompile(`(?:floatValue|intValue|stringValue)\s*=\s*([^,\s]+)`).FindStringSubmatch(constant)
	if match == nil {
		return ""
	}
	return strings.Trim(strings.Trim(match[1], `"`), "FfDdLl")
}

func normalizeFloatSuffix(code string) string {
	return regexp.MustCompile(`\b(\d+(?:\.\d+)?)[FfDdLl]\b`).ReplaceAllString(code, "$1")
}

func auditMixinConfigs(root string, modules []string) ([]string, error) {
	var problems []string
	seen := make(map[string]string)
	for _, module := range modules {
		pattern := filepath.Join(module, "src", "main", "resources", "*.mixins.json")
		configs, _ := filepath.Glob(pattern)
		for _, configPath := range configs {
			data, err := os.ReadFile(configPath)
			if err != nil {
				return nil, err
			}
			var config struct {
				Package string   `json:"package"`
				Mixins  []string `json:"mixins"`
				Client  []string `json:"client"`
				Server  []string `json:"server"`
			}
			if err := json.Unmarshal(data, &config); err != nil {
				return nil, err
			}
			relativeConfig, _ := filepath.Rel(root, configPath)
			environments := []struct {
				name    string
				entries []string
			}{
				{"mixins", config.Mixins},
				{"server", config.Server},
				{"client", config.Client},
			}
			for _, environment := range environments {
				for _, entry := range environment.entries {
					key := module + ":" + entry
					if previous := seen[key]; previous != "" {
						problems = append(problems,
							fmt.Sprintf("%s: Mixin %s is also listed by %s", relativeConfig, entry, previous))
					}
					seen[key] = relativeConfig
					expected := config.Package + "." + entry
					simple := entry
					if index := strings.LastIndex(simple, "."); index >= 0 {
						simple = simple[index+1:]
					}
					source, sourcePath := findTypeSource(module, simple)
					if source == "" {
						problems = append(problems,
							fmt.Sprintf("%s: configured Mixin %s has no source", relativeConfig, entry))
						continue
					}
					packageMatch := regexp.MustCompile(`(?m)^package\s+([\w.]+);`).FindStringSubmatch(source)
					actual := simple
					if packageMatch != nil {
						actual = packageMatch[1] + "." + simple
					}
					if actual != expected {
						problems = append(problems,
							fmt.Sprintf("%s: configured Mixin %s resolves to %s (source %s)",
								relativeConfig, entry, actual, sourcePath))
					}
					if environment.name != "client" &&
						(strings.Contains(source, "net.minecraft.client.") ||
							strings.Contains(source, "dev.arakiel.gemini.client.")) {
						problems = append(problems,
							fmt.Sprintf("%s: common/server Mixin %s references client code",
								relativeConfig, entry))
					}
				}
			}
		}
	}
	return problems, nil
}

func findTypeSource(module, simple string) (string, string) {
	pattern := regexp.MustCompile(`\b(?:class|interface|enum|record)\s+` + regexp.QuoteMeta(simple) + `\b`)
	foundSource, foundPath := "", ""
	_ = filepath.WalkDir(filepath.Join(module, "src", "main", "java"), func(path string, entry os.DirEntry, err error) error {
		if err != nil || entry.IsDir() || !strings.HasSuffix(entry.Name(), ".java") || foundPath != "" {
			return nil
		}
		data, readErr := os.ReadFile(path)
		if readErr == nil && pattern.Match(data) {
			foundSource, foundPath = string(data), path
		}
		return nil
	})
	return foundSource, foundPath
}
