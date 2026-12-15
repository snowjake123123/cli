// Package output 负责统一输出：stdout 只输出 JSON 信封（或表格），提示与警告一律写 stderr。
package output

import (
	"bytes"
	"encoding/json"
	"fmt"
	"io"
	"os"
	"strings"
)

// 单次响应超过该字节数时在 stderr 提醒收窄条件。
const largeOutputBytes = 32 * 1024

// ErrorBody 是失败信息。
type ErrorBody struct {
	Code    string `json:"code"`
	Message string `json:"message"`
	Suggest string `json:"suggest,omitempty"`
	// RetryAfter 是限流时服务端建议等待的秒数。
	RetryAfter int `json:"retryAfter,omitempty"`
	// Issues 是写操作字段校验问题（缺少必填、取值无法匹配字典等），逐项含 key、label、reason、message、candidates。
	Issues json.RawMessage `json:"issues,omitempty"`
}

// issue 是 Issues 中的一项，只用于 stderr 摘要。
type issue struct {
	Key        string   `json:"key"`
	Label      string   `json:"label"`
	Reason     string   `json:"reason"`
	Message    string   `json:"message"`
	Candidates []string `json:"candidates"`
}

// summary 是一行摘要：名称（key）：说明；候选：…
func (i issue) summary() string {
	name := i.Key
	if i.Label != "" {
		name = i.Label + "（" + i.Key + "）"
	}
	line := name + "：" + i.Message
	if len(i.Candidates) > 0 {
		line += "；候选：" + strings.Join(i.Candidates, "、")
	}
	return line
}

// Org 是本次请求生效的组织（服务端回传）。
type Org struct {
	ID   string `json:"id"`
	Name string `json:"name,omitempty"`
}

// label 是给人看的组织名；旧版服务端不回传名称时显示 ID。
func (o *Org) label() string {
	if o.Name != "" {
		return o.Name
	}
	return "组织 ID " + o.ID
}

// Envelope 是 stdout 的统一结构。
type Envelope struct {
	OK     bool   `json:"ok"`
	Action string `json:"action"`
	// Org 是本次数据所属（或将写入）的组织；回答用户时须标明。
	Org         *Org            `json:"org,omitempty"`
	Data        json.RawMessage `json:"data,omitempty"`
	NeedConfirm bool            `json:"needConfirm,omitempty"`
	Preview     json.RawMessage `json:"preview,omitempty"`
	Error       *ErrorBody      `json:"error,omitempty"`
	Hints       []string        `json:"hints,omitempty"`
	TraceID     string          `json:"traceId,omitempty"`
}

// Options 控制输出格式。
type Options struct {
	Format string
	Fields []string
}

// Print 输出信封；表格模式只渲染 data，其余信息写 stderr。
func Print(env *Envelope, opts Options) {
	if len(opts.Fields) > 0 && len(env.Data) > 0 {
		env.Data = filterFields(env.Data, opts.Fields)
	}
	if opts.Format == "table" && env.OK && len(env.Data) > 0 {
		if err := printTable(os.Stdout, env.Data); err == nil {
			printHints(env)
			return
		}
	}
	data, err := json.MarshalIndent(env, "", "  ")
	if err != nil {
		fmt.Fprintf(os.Stderr, "输出编码失败: %v\n", err)
		return
	}
	if len(data) > largeOutputBytes {
		fmt.Fprintf(os.Stderr, "提示：输出约 %d KB，建议加筛选条件、减小 --page-size 或使用 --fields\n", len(data)/1024)
	}
	os.Stdout.Write(data)
	os.Stdout.WriteString("\n")
	printHints(env)
}

// printHints 把人类可读的提示写到 stderr。
func printHints(env *Envelope) {
	if env.Org != nil {
		fmt.Fprintln(os.Stderr, "组织："+env.Org.label())
	}
	for _, h := range env.Hints {
		fmt.Fprintln(os.Stderr, "提示："+h)
	}
	if env.Error != nil {
		fmt.Fprintf(os.Stderr, "✗ %s（%s）\n", env.Error.Message, env.Error.Code)
		var issues []issue
		if json.Unmarshal(env.Error.Issues, &issues) == nil {
			for _, i := range issues {
				fmt.Fprintln(os.Stderr, "  - "+i.summary())
			}
		}
		if env.Error.Suggest != "" {
			fmt.Fprintln(os.Stderr, "  建议："+env.Error.Suggest)
		}
	}
}

// filterFields 只保留列表项/对象中的指定字段。
func filterFields(raw json.RawMessage, fields []string) json.RawMessage {
	keep := map[string]bool{}
	for _, f := range fields {
		keep[strings.TrimSpace(f)] = true
	}
	var page struct {
		List json.RawMessage `json:"list"`
	}
	if json.Unmarshal(raw, &page) == nil && len(page.List) > 0 {
		var generic map[string]json.RawMessage
		if json.Unmarshal(raw, &generic) == nil {
			generic["list"] = filterFields(page.List, fields)
			if out, err := json.Marshal(generic); err == nil {
				return out
			}
		}
	}
	var items []map[string]json.RawMessage
	if json.Unmarshal(raw, &items) == nil {
		for i := range items {
			items[i] = pickKeys(items[i], keep)
		}
		if out, err := json.Marshal(items); err == nil {
			return out
		}
	}
	var obj map[string]json.RawMessage
	if json.Unmarshal(raw, &obj) == nil {
		if out, err := json.Marshal(pickKeys(obj, keep)); err == nil {
			return out
		}
	}
	return raw
}

func pickKeys(m map[string]json.RawMessage, keep map[string]bool) map[string]json.RawMessage {
	out := map[string]json.RawMessage{}
	for k, v := range m {
		if keep[k] {
			out[k] = v
		}
	}
	return out
}

// printTable 渲染列表（data.list 或数组）为表格，对象渲染为“字段 值”两列。
func printTable(w io.Writer, raw json.RawMessage) error {
	var page struct {
		List json.RawMessage `json:"list"`
	}
	rows := raw
	if json.Unmarshal(raw, &page) == nil && len(page.List) > 0 {
		rows = page.List
	}
	trimmed := bytes.TrimSpace(rows)
	if len(trimmed) > 0 && trimmed[0] == '[' {
		var items []json.RawMessage
		if err := json.Unmarshal(rows, &items); err != nil {
			return err
		}
		if len(items) == 0 {
			fmt.Fprintln(w, "（无数据）")
			return nil
		}
		keys, err := orderedKeys(items[0])
		if err != nil {
			return err
		}
		table := [][]string{keys}
		for _, item := range items {
			var m map[string]json.RawMessage
			if err := json.Unmarshal(item, &m); err != nil {
				return err
			}
			cells := make([]string, len(keys))
			for i, k := range keys {
				cells[i] = cell(m[k])
			}
			table = append(table, cells)
		}
		writeAligned(w, table)
		return nil
	}
	keys, err := orderedKeys(rows)
	if err != nil {
		return err
	}
	var m map[string]json.RawMessage
	if err := json.Unmarshal(rows, &m); err != nil {
		return err
	}
	table := make([][]string, 0, len(keys))
	for _, k := range keys {
		table = append(table, []string{k, cell(m[k])})
	}
	writeAligned(w, table)
	return nil
}

// writeAligned 按终端显示宽度对齐各列（中日韩字符占两列），列间隔两个空格。
func writeAligned(w io.Writer, table [][]string) {
	var widths []int
	for _, row := range table {
		for i, c := range row {
			if i >= len(widths) {
				widths = append(widths, 0)
			}
			if dw := displayWidth(c); dw > widths[i] {
				widths[i] = dw
			}
		}
	}
	for _, row := range table {
		var b strings.Builder
		for i, c := range row {
			b.WriteString(c)
			if i < len(row)-1 {
				b.WriteString(strings.Repeat(" ", widths[i]-displayWidth(c)+2))
			}
		}
		fmt.Fprintln(w, b.String())
	}
}

// displayWidth 返回字符串在等宽终端中占用的列数。
func displayWidth(s string) int {
	n := 0
	for _, r := range s {
		n += runeWidth(r)
	}
	return n
}

// runeWidth 近似 East Asian Width：宽字符与全角字符计 2 列，组合符号计 0 列。
func runeWidth(r rune) int {
	switch {
	case r == 0 || (r >= 0x300 && r <= 0x36F) || r == 0x200B || (r >= 0xFE00 && r <= 0xFE0F):
		return 0
	case r >= 0x1100 && r <= 0x115F,
		r >= 0x2E80 && r <= 0x303E,
		r >= 0x3041 && r <= 0x33FF,
		r >= 0x3400 && r <= 0x4DBF,
		r >= 0x4E00 && r <= 0x9FFF,
		r >= 0xA000 && r <= 0xA4CF,
		r >= 0xAC00 && r <= 0xD7A3,
		r >= 0xF900 && r <= 0xFAFF,
		r >= 0xFE30 && r <= 0xFE4F,
		r >= 0xFF00 && r <= 0xFF60,
		r >= 0xFFE0 && r <= 0xFFE6,
		r >= 0x1F300 && r <= 0x1F64F,
		r >= 0x1F900 && r <= 0x1F9FF,
		r >= 0x20000 && r <= 0x3FFFD:
		return 2
	}
	return 1
}

// orderedKeys 按 JSON 原始顺序返回对象的键。
func orderedKeys(raw json.RawMessage) ([]string, error) {
	dec := json.NewDecoder(bytes.NewReader(raw))
	tok, err := dec.Token()
	if err != nil {
		return nil, err
	}
	if d, ok := tok.(json.Delim); !ok || d != '{' {
		return nil, fmt.Errorf("不是对象")
	}
	var keys []string
	for dec.More() {
		tok, err := dec.Token()
		if err != nil {
			return nil, err
		}
		key, _ := tok.(string)
		keys = append(keys, key)
		var skip json.RawMessage
		if err := dec.Decode(&skip); err != nil {
			return nil, err
		}
	}
	return keys, nil
}

// cell 把 JSON 值转成单元格文本。
func cell(v json.RawMessage) string {
	if len(v) == 0 || string(v) == "null" {
		return "-"
	}
	var s string
	if json.Unmarshal(v, &s) == nil {
		s = strings.ReplaceAll(s, "\n", " ")
		if len([]rune(s)) > 60 {
			s = string([]rune(s)[:60]) + "…"
		}
		return s
	}
	text := string(v)
	if len(text) > 60 {
		text = text[:60] + "…"
	}
	return text
}
