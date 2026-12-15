package output

import (
	"encoding/json"
	"strings"
	"testing"
)

func TestFilterFieldsOnPage(t *testing.T) {
	raw := json.RawMessage(`{"list":[{"customerId":1,"customerName":"A","countryName":"US"}],"total":1}`)
	out := filterFields(raw, []string{"customerId", "customerName"})
	var page struct {
		List  []map[string]any `json:"list"`
		Total int              `json:"total"`
	}
	if err := json.Unmarshal(out, &page); err != nil {
		t.Fatal(err)
	}
	if page.Total != 1 || len(page.List) != 1 || len(page.List[0]) != 2 {
		t.Fatalf("unexpected %s", out)
	}
}

func TestOrderedKeys(t *testing.T) {
	keys, err := orderedKeys(json.RawMessage(`{"b":1,"a":{"x":1},"c":[1]}`))
	if err != nil {
		t.Fatal(err)
	}
	if len(keys) != 3 || keys[0] != "b" || keys[1] != "a" || keys[2] != "c" {
		t.Fatalf("keys=%v", keys)
	}
}

func TestWriteAlignedUsesDisplayWidth(t *testing.T) {
	var b strings.Builder
	writeAligned(&b, [][]string{{"name", "level"}, {"9527客户名称", "5"}, {"ACME", "1"}})
	lines := strings.Split(strings.TrimRight(b.String(), "\n"), "\n")
	col := -1
	for _, line := range lines {
		idx := displayWidth(line[:strings.LastIndex(line, "  ")+2])
		if col >= 0 && idx != col {
			t.Fatalf("misaligned:\n%s", b.String())
		}
		col = idx
	}
}

func TestDisplayWidth(t *testing.T) {
	if displayWidth("ab客户，") != 8 {
		t.Fatalf("width=%d", displayWidth("ab客户，"))
	}
}

func TestIssueSummary(t *testing.T) {
	cases := map[string]issue{
		"国家（country）：必填；候选：中国、美国": {Key: "country", Label: "国家", Message: "必填", Candidates: []string{"中国", "美国"}},
		"foo：不支持的字段":              {Key: "foo", Message: "不支持的字段"},
	}
	for want, i := range cases {
		if got := i.summary(); got != want {
			t.Errorf("summary()=%q want %q", got, want)
		}
	}
}

// 结果带本次数据所属组织；旧版服务端不回传名称时只有 ID，展示时用 ID 兜底。
func TestEnvelopeCarriesOrg(t *testing.T) {
	data, _ := json.Marshal(&Envelope{OK: true, Action: "customer.list", Org: &Org{ID: "22", Name: "西安盖文生物"}})
	if !strings.Contains(string(data), `"org":{"id":"22","name":"西安盖文生物"}`) {
		t.Fatalf("应输出组织：%s", data)
	}
	if (&Org{ID: "22"}).label() != "组织 ID 22" {
		t.Fatal("无名称时应显示组织 ID")
	}
	data, _ = json.Marshal(&Envelope{OK: true, Action: "version"})
	if strings.Contains(string(data), `"org"`) {
		t.Fatalf("无组织的命令不输出 org：%s", data)
	}
}
