package cli

import (
	"strings"

	"github.com/spf13/cobra"
)

// metaCmd：身份、可用命令、字典、版本。
func (a *app) metaCmd() *cobra.Command {
	cmd := &cobra.Command{
		Use:   "meta",
		Short: "元数据：当前身份、可用命令、字典、写操作字段、服务端版本",
	}
	var fieldCustomer string
	fieldsCmd := &cobra.Command{
		Use:   "fields <写操作>",
		Short: "写操作的全部字段：必填项（页面固定 + 本组织字段配置）、默认值、取值来源",
		Long: `列出写操作可用的字段（--set 的 key）。写入前先查：
  required=true 的必须向用户确认取值（有 defaultValue 的可用默认值，但要让用户知道）；
  kind=OPTION 的取值必须匹配系统字典/档案，用 jiufire meta options 查可选值。

写操作：customer.create | customer.contact.create | customer.followup.create（需 --customer）
        supplier.create | product.create`,
		Example: `  jiufire meta fields customer.create
  jiufire meta fields customer.followup.create --customer 123`,
		Args: cobra.ExactArgs(1),
		RunE: func(cmd *cobra.Command, args []string) error {
			body := map[string]any{"action": args[0]}
			if err := putCustomer(body, fieldCustomer); err != nil {
				return a.badArgs("meta.fields", err.Error())
			}
			return a.invoke(cmd, call{action: "meta.fields", path: "meta/fields", body: body})
		},
	}
	fieldsCmd.Flags().StringVar(&fieldCustomer, "customer", "", "客户ID（customer.followup.create 查联系人时必填）")

	var opt struct {
		customer, keyword string
		parents           []string
	}
	optionsCmd := &cobra.Command{
		Use:   "options <写操作> <字段key>",
		Short: "选项字段的可选值（系统字典、辅助资料、基础资料、国家地区、档案）",
		Example: `  jiufire meta options customer.create traceStatus
  jiufire meta options customer.create province --parent country=美国 --keyword 加利
  jiufire meta options product.create meterUnit --keyword 个`,
		Args: cobra.ExactArgs(2),
		RunE: func(cmd *cobra.Command, args []string) error {
			body := map[string]any{"action": args[0], "key": args[1]}
			putIf(body, "keyword", opt.keyword)
			if err := putCustomer(body, opt.customer); err != nil {
				return a.badArgs("meta.options", err.Error())
			}
			parents, err := parseKV("--parent", opt.parents)
			if err != nil {
				return a.badArgs("meta.options", err.Error())
			}
			if len(parents) > 0 {
				body["parents"] = parents
			}
			return a.invoke(cmd, call{action: "meta.options", path: "meta/options", body: body})
		},
	}
	of := optionsCmd.Flags()
	of.StringVarP(&opt.keyword, "keyword", "k", "", "按名称筛选")
	of.StringArrayVar(&opt.parents, "parent", nil, "依赖字段的值 key=值，可重复（如查省州传 --parent country=美国）")
	of.StringVar(&opt.customer, "customer", "", "客户ID（customer.followup.create 必填）")

	cmd.AddCommand(
		fieldsCmd,
		optionsCmd,
		&cobra.Command{
			Use:   "whoami",
			Short: "当前用户、组织、租户与令牌到期时间",
			Args:  cobra.NoArgs,
			RunE: func(cmd *cobra.Command, args []string) error {
				return a.invoke(cmd, call{action: "meta.whoami", path: "meta/whoami"})
			},
		},
		&cobra.Command{
			Use:   "capabilities",
			Short: "当前账号可用的命令（按 ERP 菜单权限过滤）",
			Args:  cobra.NoArgs,
			RunE: func(cmd *cobra.Command, args []string) error {
				return a.invoke(cmd, call{action: "meta.capabilities", path: "meta/capabilities"})
			},
		},
		&cobra.Command{
			Use:   "dict <name>",
			Short: "字典取值：deal-status | customer-type | customer-level | follow-up-mode | contact-type",
			Long: `查询字典的 code 与名称。写入时传 code。

示例：
  jiufire meta dict deal-status
  jiufire meta dict customer-type`,
			Args: cobra.ExactArgs(1),
			RunE: func(cmd *cobra.Command, args []string) error {
				return a.invoke(cmd, call{action: "meta.dict", path: "meta/dict", body: map[string]any{"name": args[0]}})
			},
		},
		&cobra.Command{
			Use:   "version",
			Short: "服务端支持的最低/最新 CLI 版本",
			Args:  cobra.NoArgs,
			RunE: func(cmd *cobra.Command, args []string) error {
				return a.invoke(cmd, call{action: "meta.version", path: "meta/version"})
			},
		},
	)
	return cmd
}

// putCustomer 把可选的客户 ID 放入 targetId。
func putCustomer(body map[string]any, customer string) error {
	if strings.TrimSpace(customer) == "" {
		return nil
	}
	id, err := parseID(customer)
	if err != nil {
		return err
	}
	body["targetId"] = id
	return nil
}
