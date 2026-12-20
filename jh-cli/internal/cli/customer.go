package cli

import (
	"strings"
	"unicode/utf8"

	"github.com/spf13/cobra"
)

// poolKeywordMinLength 公海查询关键词最小长度，与服务端 AgentCustomerPoolScope 保持一致。
const poolKeywordMinLength = 2

// poolKeywordProblem 校验公海查询关键词：空、空白或不足 2 个字符时返回提示（不拼接关键词原文）。
func poolKeywordProblem(keyword string) string {
	trimmed := strings.TrimSpace(keyword)
	if trimmed == "" {
		return "公海查询必须提供关键词：至少 2 个字符，例如公司名的一部分"
	}
	if utf8.RuneCountInString(trimmed) < poolKeywordMinLength {
		return "公海查询关键词至少 2 个字符：1 个字符无法定位客户，请补充后再查"
	}
	return ""
}

// customerCmd：客户查询与建档。
func (a *app) customerCmd() *cobra.Command {
	cmd := &cobra.Command{
		Use:   "customer",
		Short: "客户：检索、列表、详情、全景、联系人、跟进；新建客户/联系人/联系记录（需确认）",
	}

	// list
	var list pageFlags
	var scope, dealStatus, customerType string
	var level int
	listCmd := &cobra.Command{
		Use:   "list",
		Short: "我的客户（默认）或团队客户",
		Example: `  jiufire customer list --keyword ACME
  jiufire customer list --scope team --deal-status 1`,
		Args: cobra.NoArgs,
		RunE: func(cmd *cobra.Command, args []string) error {
			body := list.body()
			putIf(body, "scope", scope)
			putIf(body, "dealStatus", dealStatus)
			putIf(body, "customerType", customerType)
			putIf(body, "customerLevel", level)
			return a.invoke(cmd, call{action: "customer.page", path: "crm/customer/page", body: body})
		},
	}
	addPageFlags(listCmd, &list, "按客户名称/编号检索")
	listCmd.Flags().StringVar(&scope, "scope", "mine", "mine 我的客户 | team 团队客户（数据权限内）")
	listCmd.Flags().StringVar(&dealStatus, "deal-status", "", "成交状态 code（先查 jiufire meta dict deal-status）")
	listCmd.Flags().StringVar(&customerType, "type", "", "客户类型 code（先查 jiufire meta dict customer-type）")
	listCmd.Flags().IntVar(&level, "level", 0, "客户等级 1-5")

	// pool
	var pool pageFlags
	poolCmd := &cobra.Command{
		Use:   "pool",
		Short: "公海客户（需至少 2 个字符关键词；只返回公司名/国家/行业/官网，客户ID仅用于定位详情）",
		Args:  cobra.NoArgs,
		RunE: func(cmd *cobra.Command, args []string) error {
			if msg := poolKeywordProblem(pool.keyword); msg != "" {
				return a.badArgs("customer.pool.page", msg)
			}
			pool.keyword = strings.TrimSpace(pool.keyword)
			return a.invoke(cmd, call{action: "customer.pool.page", path: "crm/customer/pool/page", body: pool.body()})
		},
	}
	addPageFlags(poolCmd, &pool, "按客户名称检索（必填，至少 2 个字符）")

	// search
	var search pageFlags
	var scopes string
	searchCmd := &cobra.Command{
		Use:     "search <关键字>",
		Short:   "在团队客户与公海中检索（返回 team/pool 两个结果集；公海条目只有公司名/国家/行业/官网），查重或定位客户首选",
		Example: `  jiufire customer search "ACME"`,
		Args:    cobra.ExactArgs(1),
		RunE: func(cmd *cobra.Command, args []string) error {
			search.keyword = args[0]
			// 默认或显式包含公海时，关键词至少 2 个字符（与服务端一致）；只查团队客户不受影响
			poolScopes := []string{"team", "pool"}
			if scopes != "" {
				poolScopes = strings.Split(scopes, ",")
			}
			for _, scope := range poolScopes {
				if strings.TrimSpace(scope) == "pool" {
					if msg := poolKeywordProblem(search.keyword); msg != "" {
						return a.badArgs("customer.search", msg)
					}
				}
			}
			body := search.body()
			if scopes != "" {
				body["scopes"] = strings.Split(scopes, ",")
			}
			return a.invoke(cmd, call{action: "customer.search", path: "crm/customer/search", body: body})
		},
	}
	addPageFlags(searchCmd, &search, "")
	searchCmd.Flags().StringVar(&scopes, "scope", "", "检索范围：team,pool（默认两者）")

	// get / overview / contacts
	byID := func(use, short, action, path string) *cobra.Command {
		return &cobra.Command{
			Use:   use + " <客户ID>",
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

	// followups
	var follow pageFlags
	var recordType string
	followupsCmd := &cobra.Command{
		Use:   "followups <客户ID>",
		Short: "跟进记录（默认只看联系记录；公海客户不支持，需走私海或先认领）",
		Args:  cobra.ExactArgs(1),
		RunE: func(cmd *cobra.Command, args []string) error {
			id, err := parseID(args[0])
			if err != nil {
				return a.badArgs("customer.followups", err.Error())
			}
			types := map[string]int{"all": 0, "mail": 1, "contact": 2, "suggestion": 3, "clue": 4}
			t, ok := types[recordType]
			if !ok {
				return a.badArgs("customer.followups", "--type 只能是 contact|mail|suggestion|clue|all")
			}
			body := follow.body()
			body["customerId"] = id
			body["recordType"] = t
			return a.invoke(cmd, call{action: "customer.followups", path: "crm/customer/followups", body: body})
		},
	}
	addPageFlags(followupsCmd, &follow, "")
	followupsCmd.Flags().StringVar(&recordType, "type", "contact", "contact 联系记录 | mail 邮件 | suggestion 指导建议 | clue 线索跟进 | all 全部（all/mail 会把未读邮件标为已读）")

	// create
	var c struct {
		name, shortName, dealStatus, customerType, country, website, phone, address, remarks, contactName, contactEmail string
		level                                                                                                           int
	}
	var createSets []string
	createCmd := &cobra.Command{
		Use:   "create",
		Short: "新建客户（必填与网页一致，含本组织字段配置；第一次调用只返回预览，确认后加 --confirm 重跑）",
		Long: `新建客户。必填项与网页「新增客户」一致（页面固定必填 + 本组织字段配置必录），
字典类字段（国家、跟进状态、客户来源等）必须匹配系统字典，不能随意填写。
先执行 jiufire meta fields customer.create 查看全部字段、必填项与默认值；
其他字段用 --set key=值 传入。`,
		Example: `  jiufire meta fields customer.create
  jiufire customer create --name "ACME Corp" --country 美国 --contact-name John --set contactPhone=+1-555-0100 --set traceStatus=类别待定
  # 用户确认后：
  jiufire customer create --name "ACME Corp" --country 美国 --contact-name John --set contactPhone=+1-555-0100 --set traceStatus=类别待定 --confirm cfm_xxx`,
		Args: cobra.NoArgs,
		RunE: func(cmd *cobra.Command, args []string) error {
			body := map[string]any{}
			putIf(body, "customerName", c.name)
			if err := putSets(body, createSets); err != nil {
				return a.badArgs("customer.create", err.Error())
			}
			putIf(body, "customerShortName", c.shortName)
			putIf(body, "customerLevel", c.level)
			putIf(body, "dealStatus", c.dealStatus)
			putIf(body, "customerType", c.customerType)
			putIf(body, "countryName", c.country)
			putIf(body, "website", c.website)
			putIf(body, "telephone", c.phone)
			putIf(body, "businessAddress", c.address)
			putIf(body, "remarks", c.remarks)
			putIf(body, "contactName", c.contactName)
			putIf(body, "contactEmail", c.contactEmail)
			return a.invoke(cmd, call{action: "customer.create", path: "crm/customer/create", body: body, write: true})
		},
	}
	cf := createCmd.Flags()
	addSetFlag(createCmd, &createSets, "customer.create")
	cf.StringVar(&c.name, "name", "", "客户名称（必填）")
	cf.StringVar(&c.shortName, "short-name", "", "客户简称")
	cf.IntVar(&c.level, "level", 0, "客户等级 1-5")
	cf.StringVar(&c.dealStatus, "deal-status", "", "成交状态 code（jiufire meta dict deal-status）")
	cf.StringVar(&c.customerType, "type", "", "客户类型 code（jiufire meta dict customer-type）")
	cf.StringVar(&c.country, "country", "", "国家")
	cf.StringVar(&c.website, "website", "", "官网")
	cf.StringVar(&c.phone, "phone", "", "公司电话")
	cf.StringVar(&c.address, "address", "", "经营地址")
	cf.StringVar(&c.remarks, "remarks", "", "备注")
	cf.StringVar(&c.contactName, "contact-name", "", "首要联系人姓名（必填；联系人还须至少一种联系方式，如 --set contactPhone=号码）")
	cf.StringVar(&c.contactEmail, "contact-email", "", "首要联系人邮箱")

	// contact add
	var ct struct{ customer, name, email, phone, whatsapp, duty, remarks string }
	var contactSets []string
	contactCmd := &cobra.Command{Use: "contact", Short: "客户联系人"}
	contactAdd := &cobra.Command{
		Use:   "add",
		Short: "新增联系人（必填与网页联系人弹窗一致；需确认）",
		Example: `  jiufire meta fields customer.contact.create
  jiufire customer contact add --customer 123 --name John --email john@acme.com --phone +1-555-0100 --duty 采购经理`,
		Args: cobra.NoArgs,
		RunE: func(cmd *cobra.Command, args []string) error {
			id, err := parseID(ct.customer)
			if err != nil {
				return a.badArgs("customer.contact.create", "--customer "+err.Error())
			}
			body := map[string]any{"customerId": id}
			putIf(body, "contactName", ct.name)
			if err := putSets(body, contactSets); err != nil {
				return a.badArgs("customer.contact.create", err.Error())
			}
			putIf(body, "commonMail", ct.email)
			putIf(body, "phone", ct.phone)
			putIf(body, "whatsapp", ct.whatsapp)
			putIf(body, "duty", ct.duty)
			putIf(body, "remarks", ct.remarks)
			return a.invoke(cmd, call{action: "customer.contact.create", path: "crm/customer/contact/create", body: body, write: true})
		},
	}
	af := contactAdd.Flags()
	addSetFlag(contactAdd, &contactSets, "customer.contact.create")
	af.StringVar(&ct.customer, "customer", "", "客户ID（必填）")
	af.StringVar(&ct.name, "name", "", "联系人姓名（必填）")
	af.StringVar(&ct.email, "email", "", "邮箱")
	af.StringVar(&ct.phone, "phone", "", "电话")
	af.StringVar(&ct.whatsapp, "whatsapp", "", "WhatsApp")
	af.StringVar(&ct.duty, "duty", "", "职务")
	af.StringVar(&ct.remarks, "remarks", "", "备注")
	contactCmd.AddCommand(contactAdd)

	// followup add / options
	var fu struct {
		customer, contact, mode, contactType, num, content, theme string
	}
	var followSets []string
	followupCmd := &cobra.Command{Use: "followup", Short: "联系记录：选项与新增"}
	var optionMode string
	optionsCmd := &cobra.Command{
		Use:   "options",
		Short: "跟进方式与联系方式选项（新增联系记录前先查）",
		Args:  cobra.NoArgs,
		RunE: func(cmd *cobra.Command, args []string) error {
			body := map[string]any{}
			if optionMode != "" {
				id, err := parseCode(optionMode)
				if err != nil {
					return a.badArgs("customer.followup.options", "--mode "+err.Error())
				}
				body["followUpModeId"] = id
			}
			return a.invoke(cmd, call{action: "customer.followup.options", path: "crm/customer/followup/options", body: body})
		},
	}
	optionsCmd.Flags().StringVar(&optionMode, "mode", "", "跟进方式取值，只返回该方式下的联系方式")
	followAdd := &cobra.Command{
		Use:   "add",
		Short: "新增联系记录（必填与网页联系记录弹窗一致；需确认）",
		Example: `  jiufire meta fields customer.followup.create --customer 123
  jiufire customer followup add --customer 123 --set contact=John --set followUpMode=电话 --set contactType=联系电话 --content "电话沟通了报价"`,
		Args: cobra.NoArgs,
		RunE: func(cmd *cobra.Command, args []string) error {
			customerID, err := parseID(fu.customer)
			if err != nil {
				return a.badArgs("customer.followup.create", "--customer "+err.Error())
			}
			body := map[string]any{"customerId": customerID}
			// 旧参数：传 ID；新写法用 --set 传名称，由服务端匹配
			ids := []struct{ flag, key, value string }{
				{"--contact", "contactId", fu.contact},
				{"--contact-type", "contactTypeId", fu.contactType},
			}
			for _, item := range ids {
				if strings.TrimSpace(item.value) == "" {
					continue
				}
				id, err := parseID(item.value)
				if err != nil {
					return a.badArgs("customer.followup.create", item.flag+" "+err.Error())
				}
				body[item.key] = id
			}
			if strings.TrimSpace(fu.mode) != "" {
				mode, err := parseCode(fu.mode)
				if err != nil {
					return a.badArgs("customer.followup.create", "--mode "+err.Error())
				}
				body["followUpModeId"] = mode
			}
			putIf(body, "content", fu.content)
			if err := putSets(body, followSets); err != nil {
				return a.badArgs("customer.followup.create", err.Error())
			}
			putIf(body, "contactNum", fu.num)
			putIf(body, "recordTheme", fu.theme)
			return a.invoke(cmd, call{action: "customer.followup.create", path: "crm/customer/followup/create", body: body, write: true})
		},
	}
	ff := followAdd.Flags()
	addSetFlag(followAdd, &followSets, "customer.followup.create")
	ff.StringVar(&fu.customer, "customer", "", "客户ID（必填）")
	ff.StringVar(&fu.contact, "contact", "", "联系人ID（jiufire customer contacts；也可 --set contact=姓名）")
	ff.StringVar(&fu.mode, "mode", "", "跟进方式取值（jiufire customer followup options；也可 --set followUpMode=名称）")
	ff.StringVar(&fu.contactType, "contact-type", "", "联系方式ID（也可 --set contactType=名称）")
	ff.StringVar(&fu.num, "contact-num", "", "联系号码/账号（不填取联系人在该联系方式下的号码）")
	ff.StringVar(&fu.content, "content", "", "跟进内容")
	ff.StringVar(&fu.theme, "theme", "", "主题（不填时与网页一样取跟进内容第一行的前 20 字）")
	followupCmd.AddCommand(optionsCmd, followAdd)

	cmd.AddCommand(
		listCmd, poolCmd, searchCmd,
		byID("get", "客户详情（私海含前5个联系人；公海客户只返回公司名/国家/行业/官网）", "customer.detail", "crm/customer/detail"),
		byID("overview", "客户全景：详情+最近联系记录+报价+销售（准备跟进前首选，一次调用；公海客户不支持）", "customer.overview", "crm/customer/overview"),
		byID("contacts", "客户全部联系人（公海客户不支持，需走私海或先认领）", "customer.contacts", "crm/customer/contacts"),
		followupsCmd, createCmd, contactCmd, followupCmd,
	)
	return cmd
}
