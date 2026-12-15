package cli

import (
	"strings"

	"github.com/spf13/cobra"
)

// productCmd：产品查询与简化建档。
func (a *app) productCmd() *cobra.Command {
	cmd := &cobra.Command{
		Use:   "product",
		Short: "产品：列表、详情、货源（产品×供货商）；简化建档（需确认）",
	}
	var list pageFlags
	var categoryID string
	listCmd := &cobra.Command{
		Use:     "list",
		Short:   "产品列表（按 ERP 产品分类授权范围）",
		Example: `  jiufire product list --keyword "LED"`,
		Args:    cobra.NoArgs,
		RunE: func(cmd *cobra.Command, args []string) error {
			body := list.body()
			if categoryID != "" {
				id, err := parseID(categoryID)
				if err != nil {
					return a.badArgs("product.page", "--category "+err.Error())
				}
				body["categoryId"] = id
			}
			return a.invoke(cmd, call{action: "product.page", path: "product/page", body: body})
		},
	}
	addPageFlags(listCmd, &list, "按产品编号/名称检索")
	listCmd.Flags().StringVar(&categoryID, "category", "", "产品分类ID")

	byID := func(use, short, action, path string) *cobra.Command {
		return &cobra.Command{
			Use:   use + " <产品ID>",
			Short: short,
			Args:  cobra.ExactArgs(1),
			RunE: func(cmd *cobra.Command, args []string) error {
				id, err := parseID(args[0])
				if err != nil {
					return a.badArgs(action, err.Error())
				}
				return a.invoke(cmd, call{action: action, path: path, body: map[string]any{"id": id}})
			},
		}
	}

	var p struct{ name, spec, model, unit, unitEn, categories, remark string }
	var sets []string
	createCmd := &cobra.Command{
		Use:   "create",
		Short: "新建产品（必填与网页产品档案一致，含本组织字段配置；需确认）",
		Long: `新建产品档案。必填项与网页「产品档案 → 新增」一致：中文名称、英文名称、产品分类、计量单位，
以及本组织字段配置的必录项；分类、计量单位、品牌、海关编码等必须匹配系统资料。
包装信息、货源（供货商）各可带一行，字段键分别以 pack、supplier 开头。
先执行 jiufire meta fields product.create 查看全部字段、必填项与默认值；其他字段用 --set key=值 传入。
中文名、型号、中英文规格都相同视为重复，会失败。`,
		Example: `  jiufire meta fields product.create
  jiufire product create --name "LED 灯泡" --set pdEnName="LED Bulb" --spec "E27 9W" --model "LB-9W" --unit 个 --set categories=灯具`,
		Args: cobra.NoArgs,
		RunE: func(cmd *cobra.Command, args []string) error {
			body := map[string]any{}
			putIf(body, "pdCnName", p.name)
			putIf(body, "specsCnName", p.spec)
			putIf(body, "pdCnModel", p.model)
			putIf(body, "meterUnitName", p.unit)
			if err := putSets(body, sets); err != nil {
				return a.badArgs("product.create", err.Error())
			}
			putIf(body, "remark", p.remark)
			if p.categories != "" {
				var ids []int64
				for _, s := range strings.Split(p.categories, ",") {
					id, err := parseID(s)
					if err != nil {
						return a.badArgs("product.create", "--category "+err.Error())
					}
					ids = append(ids, id)
				}
				body["categoryIds"] = ids
			}
			return a.invoke(cmd, call{action: "product.create", path: "product/create", body: body, write: true})
		},
	}
	f := createCmd.Flags()
	addSetFlag(createCmd, &sets, "product.create")
	f.StringVar(&p.name, "name", "", "中文名称（必填）")
	f.StringVar(&p.spec, "spec", "", "中文规格")
	f.StringVar(&p.model, "model", "", "中文型号")
	f.StringVar(&p.unit, "unit", "", "计量单位（必填，须是业务资料中的计量单位，如 个、套）")
	f.StringVar(&p.unitEn, "unit-en", "", "已不使用")
	_ = f.MarkDeprecated("unit-en", "计量单位按 --unit 匹配业务资料，不再需要英文名")
	f.StringVar(&p.categories, "category", "", "产品分类ID，多个逗号分隔")
	f.StringVar(&p.remark, "remark", "", "备注")

	cmd.AddCommand(listCmd,
		byID("get", "产品详情（含前10条货源）", "product.detail", "product/detail"),
		byID("suppliers", "产品货源：哪些供货商供这个产品（主供货商/相关供应商/生产厂家、厂家货号）", "product.suppliers", "product/suppliers"),
		createCmd)
	return cmd
}
