# 联系人角色标签

按职务原文匹配关键词（不区分大小写）。一个人匹配多个标签时取重要度最高的，例如 “Purchasing Director” 记为“采购”，“Sales Director” 记为“销售 / 市场”（我们不卖给对方销售），“Managing Director / Owner” 记为“老板 / 高管”。职务为空或无法判断时记“无法判断”，重要度低，注明“职务不明”。

| 标签 | 重要度 | 英文关键词 | 其他常见语言 |
|---|---|---|---|
| 老板 / 高管 | 高 | Owner, Founder, Co-founder, President, CEO, Managing Director, MD, General Manager, GM, Director（不带 Sales/Marketing）, Partner, Proprietor, Chairman, COO | 西：Propietario, Gerente General, Director General；葡：Proprietário, Diretor Geral, Sócio；德：Inhaber, Geschäftsführer；法：Gérant, Directeur Général, PDG；意：Titolare, Amministratore Delegato；俄：Владелец, Генеральный директор；阿：مدير عام |
| 采购 | 高 | Purchasing, Procurement, Buyer, Sourcing, Purchase Manager, Category Manager, Supply Manager, Merchandiser（零售/品牌商） | 西：Compras, Jefe de Compras, Comprador；葡：Compras, Comprador；德：Einkauf, Einkäufer；法：Achats, Acheteur；意：Acquisti, Buyer；俄：Закупки, Закупщик |
| 技术 / 产品 / 质量 | 中 | Engineer, Technical, R&D, Product Manager, Product Development, QC, QA, Quality | 西：Ingeniero, Calidad；德：Technik, Qualität；法：Ingénieur, Qualité |
| 物流 / 进口 | 中 | Logistics, Import, Shipping, Supply Chain, Customs, Operations | 西：Logística, Importación；德：Logistik, Import；法：Logistique, Import |
| 财务 | 低 | Finance, Accounting, Accounts Payable, CFO, Controller, Treasury | 西：Finanzas, Contabilidad；德：Buchhaltung, Finanzen；法：Comptabilité |
| 销售 / 市场 | 低 | Sales, Marketing, Business Development, BD, Account Manager, Customer Service | 西：Ventas, Comercial；德：Vertrieb, Verkauf；法：Ventes, Commercial |

注意：

- 小公司常见“老板兼采购”，按老板 / 高管记，并在备注写“兼采购”。
- “Director” 单独出现时视为高管；“Sales Director / Marketing Director” 仍是销售 / 市场。
- 标签写入 ERP 时放在职务字段括号里，例如 `Purchasing Manager（采购）`、`Geschäftsführer（老板/高管）`。
