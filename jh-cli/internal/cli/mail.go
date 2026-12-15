package cli

import (
	"os"
	"strings"

	"github.com/spf13/cobra"
)

// mailCmd：邮件只读与保存草稿（不发送）。
func (a *app) mailCmd() *cobra.Command {
	cmd := &cobra.Command{
		Use:   "mail",
		Short: "邮件：我的邮箱、列表、检索、详情；保存草稿（不发送，需确认）",
	}
	accountsCmd := &cobra.Command{
		Use:   "accounts",
		Short: "我的邮箱账号（后续命令的 --account）",
		Args:  cobra.NoArgs,
		RunE: func(cmd *cobra.Command, args []string) error {
			return a.invoke(cmd, call{action: "mail.accounts", path: "mail/accounts"})
		},
	}

	var list pageFlags
	var account, folder, since string
	var unread bool
	listCmd := &cobra.Command{
		Use:     "list",
		Short:   "邮件列表：收件箱（默认）/ 发件箱 / 草稿箱",
		Example: `  jiufire mail list --account 123 --unread`,
		Args:    cobra.NoArgs,
		RunE: func(cmd *cobra.Command, args []string) error {
			id, err := parseID(account)
			if err != nil {
				return a.badArgs("mail.page", "--account "+err.Error()+"（由你先执行 jiufire mail accounts 查看）")
			}
			body := list.body()
			body["accountId"] = id
			putIf(body, "folder", folder)
			putIf(body, "unread", unread)
			putIf(body, "since", since)
			return a.invoke(cmd, call{action: "mail.page", path: "mail/page", body: body})
		},
	}
	addPageFlags(listCmd, &list, "按主题/内容检索")
	listCmd.Flags().StringVar(&account, "account", "", "邮箱账号ID（必填）")
	listCmd.Flags().StringVar(&folder, "folder", "inbox", "inbox | sent | draft")
	listCmd.Flags().BoolVar(&unread, "unread", false, "只看未读（收件箱）")
	listCmd.Flags().StringVar(&since, "since", "", "起始日期 yyyy-MM-dd")

	var search pageFlags
	var from, to, sSince, until string
	searchCmd := &cobra.Command{
		Use:   "search",
		Short: "在我的全部邮箱收件箱中检索",
		Example: `  jiufire mail search --from john@acme.com
  jiufire mail search --keyword 报价 --since 2026-10-01`,
		Args: cobra.NoArgs,
		RunE: func(cmd *cobra.Command, args []string) error {
			body := search.body()
			putIf(body, "fromAddress", from)
			putIf(body, "toAddress", to)
			putIf(body, "since", sSince)
			putIf(body, "until", until)
			return a.invoke(cmd, call{action: "mail.search", path: "mail/search", body: body})
		},
	}
	addPageFlags(searchCmd, &search, "按主题/内容检索")
	searchCmd.Flags().StringVar(&from, "from", "", "发件人邮箱")
	searchCmd.Flags().StringVar(&to, "to", "", "收件人邮箱")
	searchCmd.Flags().StringVar(&sSince, "since", "", "起始日期 yyyy-MM-dd")
	searchCmd.Flags().StringVar(&until, "until", "", "结束日期 yyyy-MM-dd")

	var full bool
	getCmd := &cobra.Command{
		Use:   "get <邮件ID>",
		Short: "邮件详情（正文转纯文本，默认前 4000 字；附件只列名称）",
		Args:  cobra.ExactArgs(1),
		RunE: func(cmd *cobra.Command, args []string) error {
			id, err := parseID(args[0])
			if err != nil {
				return a.badArgs("mail.detail", err.Error())
			}
			body := map[string]any{"mailId": id}
			putIf(body, "full", full)
			return a.invoke(cmd, call{action: "mail.detail", path: "mail/detail", body: body})
		},
	}
	getCmd.Flags().BoolVar(&full, "full", false, "返回完整正文")

	var d struct{ account, from, to, cc, bcc, subject, body, bodyFile, replyTo string }
	draftCmd := &cobra.Command{Use: "draft", Short: "邮件草稿"}
	draftCreate := &cobra.Command{
		Use:   "create",
		Short: "保存草稿到 ERP 草稿箱（不会发送；需确认）",
		Long: `保存邮件草稿，与网页「保存草稿」同口径：收件人、主题、正文都可以后补（但不能全空）；
发件邮箱用 --account（ID）或 --from（地址）指定，须是本人的邮箱账号，都不填时取第一个邮箱账号。`,
		Example: `  jiufire mail draft create --from sales@acme.com --to john@acme.com --subject "Re: Quotation" --body-file reply.txt --reply-to 456`,
		Args:    cobra.NoArgs,
		RunE: func(cmd *cobra.Command, args []string) error {
			body := map[string]any{}
			if strings.TrimSpace(d.account) != "" {
				accountID, err := parseID(d.account)
				if err != nil {
					return a.badArgs("mail.draft.create", "--account "+err.Error())
				}
				body["accountId"] = accountID
			}
			putIf(body, "from", d.from)
			text := d.body
			if d.bodyFile != "" {
				raw, err := os.ReadFile(d.bodyFile)
				if err != nil {
					return a.badArgs("mail.draft.create", "读取 --body-file 失败："+err.Error())
				}
				text = string(raw)
			}
			putIf(body, "to", splitList(d.to))
			putIf(body, "cc", splitList(d.cc))
			putIf(body, "bcc", splitList(d.bcc))
			putIf(body, "subject", d.subject)
			if strings.TrimSpace(text) != "" {
				body["bodyText"] = text
			}
			if d.replyTo != "" {
				id, err := parseID(d.replyTo)
				if err != nil {
					return a.badArgs("mail.draft.create", "--reply-to "+err.Error())
				}
				body["replyToMailId"] = id
			}
			return a.invoke(cmd, call{action: "mail.draft.create", path: "mail/draft/create", body: body, write: true})
		},
	}
	f := draftCreate.Flags()
	f.StringVar(&d.account, "account", "", "发件邮箱账号ID（jiufire mail accounts；不填取第一个邮箱账号）")
	f.StringVar(&d.from, "from", "", "发件邮箱地址（与 --account 二选一）")
	f.StringVar(&d.to, "to", "", "收件人，逗号分隔")
	f.StringVar(&d.cc, "cc", "", "抄送，逗号分隔")
	f.StringVar(&d.bcc, "bcc", "", "密送，逗号分隔")
	f.StringVar(&d.subject, "subject", "", "主题")
	f.StringVar(&d.body, "body", "", "正文（纯文本）")
	f.StringVar(&d.bodyFile, "body-file", "", "从文件读取正文（长正文推荐）")
	f.StringVar(&d.replyTo, "reply-to", "", "回复的邮件ID")
	draftCmd.AddCommand(draftCreate)

	cmd.AddCommand(accountsCmd, listCmd, searchCmd, getCmd, draftCmd)
	return cmd
}

func splitList(s string) []string {
	var out []string
	for _, item := range strings.FieldsFunc(s, func(r rune) bool { return r == ',' || r == ';' }) {
		if v := strings.TrimSpace(item); v != "" {
			out = append(out, v)
		}
	}
	return out
}
