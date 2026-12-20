package cli

import (
	"errors"
	"testing"

	"jiufire.com/jh-cli/internal/client"
)

func TestPoolKeywordTooShort(t *testing.T) {
	cases := []struct {
		keyword string
		want    bool
	}{
		{"", true},
		{"   ", true},
		{"\t\n", true},
		{"\u3000", true},
		{"麦", true},
		{" 麦 ", true},
		{"麦德", false},
		{"麦德龙", false},
		{"AB", false},
		{" A ", true},
	}
	for _, c := range cases {
		if got := poolKeywordTooShort(c.keyword); got != c.want {
			t.Errorf("poolKeywordTooShort(%q)=%v want %v", c.keyword, got, c.want)
		}
	}
}

func TestPoolScopeRequested(t *testing.T) {
	cases := map[string]bool{
		"":          true,
		"pool":      true,
		"team,pool": true,
		" pool ":    true,
		"team":      false,
		" team ":    false,
	}
	for scopes, want := range cases {
		if got := poolScopeRequested(scopes); got != want {
			t.Errorf("poolScopeRequested(%q)=%v want %v", scopes, got, want)
		}
	}
}

func TestPoolCommandRejectsKeywordShorterThanTwo(t *testing.T) {
	cases := []struct {
		name string
		args []string
	}{
		{"missing", nil},
		{"blank", []string{"--keyword", "   "}},
		{"one-char", []string{"--keyword", "麦"}},
		{"one-char-with-spaces", []string{"--keyword", " 麦 "}},
	}
	for _, c := range cases {
		t.Run(c.name, func(t *testing.T) {
			a := &app{version: "test"}
			root := a.rootCmd()
			root.SetArgs(append([]string{"customer", "pool"}, c.args...))
			err := root.Execute()
			var ee *exitError
			if !errors.As(err, &ee) || ee.code != client.ExitBadArgs {
				t.Fatalf("err=%v，期望退出码 %d（公海关键词前置校验）", err, client.ExitBadArgs)
			}
		})
	}
}

func TestSearchCommandRejectsPoolKeywordShorterThanTwo(t *testing.T) {
	cases := []struct {
		name string
		args []string
	}{
		{"default-scopes", []string{"customer", "search", "麦"}},
		{"pool-scope", []string{"customer", "search", "麦", "--scope", "pool"}},
		{"single-char-with-spaces", []string{"customer", "search", " 麦 ", "--scope", "team,pool"}},
	}
	for _, c := range cases {
		t.Run(c.name, func(t *testing.T) {
			a := &app{version: "test"}
			root := a.rootCmd()
			root.SetArgs(c.args)
			err := root.Execute()
			var ee *exitError
			if !errors.As(err, &ee) || ee.code != client.ExitBadArgs {
				t.Fatalf("err=%v，期望退出码 %d（公海检索前置校验）", err, client.ExitBadArgs)
			}
		})
	}
}
