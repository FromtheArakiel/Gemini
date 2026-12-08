package main

import (
	"fmt"
	"os"
	"path/filepath"
)

func main() {
	root, err := findProjectRoot()
	if err != nil {
		fmt.Fprintln(os.Stderr, "mixin-audit:", err)
		os.Exit(1)
	}
	if err := runMixinAudit(root, os.Args[1:]); err != nil {
		fmt.Fprintln(os.Stderr, "mixin-audit:", err)
		os.Exit(1)
	}
}

func findProjectRoot() (string, error) {
	current, err := os.Getwd()
	if err != nil {
		return "", err
	}
	for {
		settings := filepath.Join(current, "settings.gradle")
		if info, statErr := os.Stat(settings); statErr == nil && !info.IsDir() {
			return current, nil
		}
		parent := filepath.Dir(current)
		if parent == current {
			return "", fmt.Errorf("cannot find Gemini project root")
		}
		current = parent
	}
}
