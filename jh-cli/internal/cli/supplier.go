package cli

import (
	"github.com/spf13/cobra"
)

// supplierCmd：供货商查询与建档。
func (a *app) supplierCmd() *cobra.Command {
	cmd := &cobra.Command{
		Use:   "supplier",
		Short: "供货商：列表、详情；新建（需确认）",
	}
	var list pageFlags
	listCmd := &cobra.Command{
		Use:     "list",
		Short:   "供货商列表（数据权限内）",
		Example: `  jiufire supplier list --keyword "深圳"`,
		Args:    cobra.NoArgs,
		RunE: func(cmd *cobra.Command, args []string) error {
			return a.invoke(cmd, call{action: "supplier.page", path: "bp/supplier/page", body: list.body()})
		},
	}
	addPageFlags(listCmd, &list, "按供货商编号/名称检索")

	getCmd := &cobra.Command{
		Use:   "get <供货商ID>",
		Short: "供货商详情（含前5个联系人）",
		Args:  cobra.ExactArgs(1),
		RunE: func(cmd *cobra.Command, args []string) error {
			id, err := parseID(args[0])
			if err != nil {
				return a.badArgs("supplier.detail", err.Error())
			}
			return a.invoke(cmd, call{action: "supplier.detail", path: "bp/supplier/detail", body: map[string]any{"id": id}})
		},
	}

	var s struct{ name, shortName, website, mainProduct, country, address, phone, creditCode, contactName, contactEmail string }
	var level int
	var sets []string
	createCmd := &cobra.Command{
		Use:   "create",
		Short: "新建供货商（必填与网页一致，含本组织字段配置；同名或信用代码重复会失败；需确认）",
		Long: `新建供货商。必填项与网页「新增供货商」一致：名称、分管人、分类、等级、国家、省州、成立日期，
以及本组织字段配置的必录项；字典类字段必须匹配系统字典。联系人可不填，填写时姓名与联系电话必填。
先执行 jiufire meta fields supplier.create 查看全部字段、必填项与默认值；其他字段用 --set key=值 传入。`,
		Example: `  jiufire meta fields supplier.create
  jiufire supplier create --name "深圳XX电子有限公司" --country 中国 --set province=广东 --set establishDate=2015-06-01 --main-product "LED,电源"`,
		Args: cobra.NoArgs,
		RunE: func(cmd *cobra.Command, args []string) error {
			body := map[string]any{}
			putIf(body, "supplierName", s.name)
			if err := putSets(body, sets); err != nil {
				return a.badArgs("supplier.create", err.Error())
			}
			putIf(body, "supplierShortName", s.shortName)
			putIf(body, "supplierLevel", level)
			putIf(body, "supplierWebsite", s.website)
			putIf(body, "mainProduct", s.mainProduct)
			putIf(body, "countryName", s.country)
			putIf(body, "businessAddress", s.address)
			putIf(body, "telephone", s.phone)
			putIf(body, "certificatesNo", s.creditCode)
			putIf(body, "contactName", s.contactName)
			putIf(body, "contactEmail", s.contactEmail)
			return a.invoke(cmd, call{action: "supplier.create", path: "bp/supplier/create", body: body, write: true})
		},
	}
	f := createCmd.Flags()
	addSetFlag(createCmd, &sets, "supplier.create")
	f.StringVar(&s.name, "name", "", "供货商名称（必填）")
	f.StringVar(&s.shortName, "short-name", "", "简称")
	f.IntVar(&level, "level", 0, "等级 1-5")
	f.StringVar(&s.website, "website", "", "官网")
	f.StringVar(&s.mainProduct, "main-product", "", "主营产品，逗号分隔")
	f.StringVar(&s.country, "country", "", "国家")
	f.StringVar(&s.address, "address", "", "经营地址")
	f.StringVar(&s.phone, "phone", "", "公司总机")
	f.StringVar(&s.creditCode, "credit-code", "", "统一社会信用代码")
	f.StringVar(&s.contactName, "contact-name", "", "联系人姓名")
	f.StringVar(&s.contactEmail, "contact-email", "", "联系人邮箱")

	cmd.AddCommand(listCmd, getCmd, createCmd)
	return cmd
}
