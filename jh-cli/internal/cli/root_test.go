package cli

import (
	"encoding/json"
	"strings"
	"testing"
)

func TestShellQuote(t *testing.T) {
	cases := map[string]string{
		"ACME":       "ACME",
		"ACME Corp":  "'ACME Corp'",
		"it's":       `'it'\''s'`,
		"":           "''",
		"a@b.com":    "a@b.com",
		"--name=X Y": "'--name=X Y'",
	}
	for in, want := range cases {
		if got := shellQuote(in); got != want {
			t.Errorf("shellQuote(%q)=%q want %q", in, got, want)
		}
	}
}

func TestVersionLess(t *testing.T) {
	if !versionLess("1.2.3", "1.10.0") {
		t.Error("1.2.3 < 1.10.0")
	}
	if versionLess("v1.2.3", "1.2.3") {
		t.Error("equal versions")
	}
	if versionLess("0.0.0-dev", "") {
		t.Error("empty target must not be less")
	}
	if !versionLess("0.0.0-dev", "0.1.0") {
		t.Error("dev < 0.1.0")
	}
}

func TestPageHints(t *testing.T) {
	data, _ := json.Marshal(map[string]any{"pageNum": 1, "pageSize": 20, "total": 45, "hasMore": true})
	hints := pageHints(data)
	if len(hints) != 1 {
		t.Fatalf("hints=%v", hints)
	}
	if pageHints(json.RawMessage(`{"customerId":1}`)) != nil {
		t.Error("non-page data must have no hints")
	}
}

func TestConfirmTokenOf(t *testing.T) {
	if got := confirmTokenOf(json.RawMessage(`{"confirmToken":"cfm_x"}`)); got != "cfm_x" {
		t.Errorf("got %q", got)
	}
	if got := confirmTokenOf(nil); got != "<confirmToken>" {
		t.Errorf("got %q", got)
	}
}

func TestPageHintsAcceptsNumbersAndStrings(t *testing.T) {
	for _, raw := range []string{
		`{"list":[],"pageNum":1,"pageSize":20,"total":45,"hasMore":true}`,
		`{"list":[],"pageNum":"1","pageSize":"20","total":"45","hasMore":true}`,
	} {
		hints := pageHints(json.RawMessage(raw))
		if len(hints) != 1 || !strings.Contains(hints[0], "共 45 条") || !strings.Contains(hints[0], "--page 2") {
			t.Fatalf("raw=%s hints=%v", raw, hints)
		}
	}
}

func TestPutSets(t *testing.T) {
	body := map[string]any{}
	if err := putSets(body, []string{"country=美国", " traceStatus = 类别待定 ", "remarks=a=b", "country=加拿大"}); err != nil {
		t.Fatal(err)
	}
	fields := body["fields"].(map[string]string)
	if fields["country"] != "加拿大" || fields["traceStatus"] != "类别待定" || fields["remarks"] != "a=b" {
		t.Fatalf("unexpected fields: %v", fields)
	}
	if err := putSets(map[string]any{}, []string{"novalue"}); err == nil {
		t.Fatal("missing = should fail")
	}
	if _, err := parseKV("--parent", []string{"=x"}); err == nil {
		t.Fatal("empty key should fail")
	}
	empty := map[string]any{}
	if err := putSets(empty, nil); err != nil || len(empty) != 0 {
		t.Fatal("no --set should leave body untouched")
	}
}

// 升级目标取“最新版本”和“最低版本”中较高的一个：最新版本指向还没更新时，也能升到最低版本。
func TestUpgradeTargetNotBelowMinimum(t *testing.T) {
	cases := []struct{ latest, min, want string }{
		{"0.3.0", "0.4.0", "0.4.0"},
		{"0.5.0", "0.4.0", "0.5.0"},
		{"0.4.0", "", "0.4.0"},
		{"", "0.4.0", "0.4.0"},
		{"", "", ""},
		{"v0.4.1", "0.4.0", "v0.4.1"},
	}
	for _, c := range cases {
		if got := upgradeTarget(c.latest, c.min); got != c.want {
			t.Fatalf("upgradeTarget(%q, %q) = %q，期望 %q", c.latest, c.min, got, c.want)
		}
	}
}
