-- =====================================================================================
-- 【风控管理-脚本合集】05_menu_request_path_fill.sql（dev1-erp 库执行）
-- 补全 sys_menu.request_path：全部业务模块 + 工作台/协同办公/业务伙伴/营销管理/邮件管理
--   /人力资源/数据管家/系统设置/沟通 及下级（v3：路径均为前端真实 API，非权限转义）
-- v4：补充 APP 端（jiuhuo-erp-mobile）各模块接口路径。APP 端模块前缀与 Web 不同：
--   /app/crm(客户) /app/product(产品) /app/wms(仓储) /app/workflow(审批)
--   /app/message(消息) /app/work(待办)；订单(/biz)/邮件(/mail)/聊天(/chat)
--   /展会(/marketing) 与 Web 同前缀无需补充。仅补「主详情/页面级」接口，
--   二级子接口(如 entry/detailProduct、ladderAndPacking)与权限预检(/auth/check/)不补，
--   避免一次点击被重复计数。
-- =====================================================================================
-- 生成规则：
--   1. 叶子=前端实际调用的列表/详情接口（module 前缀 + 接口路径）
--   2. 无前端页面菜单（广告管理/智能线索/线索工具/企业微信）不生成路径
--   3. 父级/顶级=子树全部叶子 request_path 逗号合并去重
--   4. 覆盖式 UPDATE，可重复执行
-- =====================================================================================
SET NAMES utf8mb4;

USE dev1-erp;

-- 0) 预览：将生成的 request_path
SELECT menu_id, menu_type, menu_name, request_path AS new_value
FROM sys_menu
WHERE menu_id IN (
  1,
  2,
  3,
  5,
  6,
  7,
  8,
  9,
  10,
  11,
  13,
  16,
  1654299034910900226,
  1943558170154840064,
  1947139686979706880,
  1953657509464154112,
  1847088106097442816,
  1847182961592950784,
  1851861380966670336,
  1851862066106228736,
  1910496897832312832,
  1914154817895882752,
  1914957085630943232,
  1922172782280937472,
  1662028190159409154,
  1668154455753584641,
  1668420618866036738,
  1677157784491204610,
  1852185730978250752,
  1640281163013357570,
  1640281223658799106,
  1892085503352414208,
  1909787903553626112,
  1943201731920363520,
  1914160892133072896,
  1914161031853727744,
  1643922710480478210,
  1648223921266417665,
  1654722304114806786,
  1610509275554271233,
  1645229920859488257,
  1645230209683456001,
  1645230753969897473,
  1866713915590275072,
  1939573666568810496,
  1654299096802050050,
  1654722767358906369,
  1654722847193288706,
  1943592819042656256,
  1958514275916574720,
  1959799189978525696,
  1674255266468409346,
  1674324226194186241,
  1674324654541676546,
  1674325029571174402,
  1674325382840623105,
  1674325821438992385,
  1674326358318292993,
  1787746943037308928,
  1870344803574095872,
  1668421750992572417,
  1668783145923457025,
  1674610154298281985,
  1674610907674972162,
  1668154550217699329,
  1668154633906647041,
  1668901189966462977,
  1668901509605982210,
  1915305783307374592,
  1915686104045551616,
  1922832683856666624,
  1674243161937760258,
  1803372320339984384,
  1803372727304912896,
  1610832702581583874,
  1610836652961640450,
  1610836801075097602,
  1631179373935751169,
  1631244446814449666,
  1792462844999467008,
  1833744329802645504,
  71,
  111,
  1640281828401938433,
  1895274025987194880,
  1910496827732910080,
  1955470751017033728,
  1881000000011,
  1881000000012,
  1881000000013,
  1893934151581634560,
  1893935860454330368,
  1815290464929673216,
  1815290737219694592,
  1821738489222762496,
  1825718583675146240,
  1826499494817480704,
  1938407727366262784,
  1938408268431478784,
  1938408533045923840,
  1938408620027400192,
  1610829582925377538,
  1610830391759155202,
  1914234087368384512,
  1677561684181221378,
  1677561771636654081,
  1648223995836948481,
  1654722517818789890,
  1654722960376582146,
  1663008436351938562,
  1803357280371146752,
  1803357842558877696,
  1803357982669602816,
  1803358130313297920,
  1646062441889763331,
  1641359261175017474,
  1676067255512076290,
  1676067378187079681,
  1676067498223865857,
  1640281416953298946,
  1668149724675084289,
  1668150606863101953,
  1669597519193923585,
  1669597720558264322,
  1668149541132341249,
  1675035712731410434,
  1654035172572393473,
  1654035586843799553,
  1661986653494214658,
  1664097400281387010,
  1654034890354454530,
  17,
  18,
  19,
  20,
  74,
  112,
  1641358861462040578,
  1641359167323271170,
  1640280389818580993,
  1640280474858094593,
  1640280574317625346,
  1640280677807882242,
  1640280188538126338,
  1608721483884199937,
  1676066997801455618,
  1643080767392010242,
  1643081395094769666,
  1643081585813966850,
  1643081987682816001,
  1610476370920624129,
  1610480052479348737,
  1610514044646948865,
  1610516955422621698,
  1610520911402074113,
  1610531223945707521,
  1610549196240531458,
  1610558093722464258,
  1610571387053092865,
  1634072085795213313,
  1677158089752649730,
  1677558666807312386,
  1681844983347515394,
  1662028521278738434,
  1664814819585495041,
  1670763966620676098,
  1681844491473096706,
  1881000000001,
  1631121699362881538,
  1608736372090515457,
  1610181847795384322,
  1610187716616536066,
  1610440707198185474,
  1640613279764905985,
  1634073403431620610,
  1674014995256860674,
  1640281896987197441,
  1674242802385244162,
  1732707358027112448,
  1736944218144276480,
  1722549609251115008,
  1722549949807628288,
  1739126081545863168,
  1696851494634041346,
  1719171646233153536,
  1719557484498554880,
  1727152580878495744,
  1734766802391113728,
  1689461081466847553,
  1724357234805092352,
  1777617864514506752,
  1737667372875595776,
  1685820161049300994,
  1737674685650862080,
  1777642055796215808,
  1784777239087775744,
  1714516176415395840,
  1714516378832506880,
  1734765741861347328,
  1736564095209472000,
  1696851996918722565,
  1696851996918722568,
  1714515866364055552,
  1734766127175278592,
  1737667492241293312,
  1737674335715885056,
  1737674617900269568,
  1737674737542791168,
  1726520518403907585,
  1722549184611389440,
  1739125354253549568,
  1696851996918722569,
  1732667210530906112,
  1777617676089593856,
  1777641140074795008,
  1777641203543003136,
  1696851996918722562,
  1780506752947740672,
  1781239618325331968,
  1689461081466847316,
  1745392494241738752,
  1653946128991633410,
  1807965066766086144,
  1968490055186640897,
  2032620922875305984,
  2032621246218395648,
  2054751609308794880,
  2009897774702481408,
  2027203721406083072,
  1978038333087490048,
  2044957034006663168,
  2044956074903556096,
  2044956403263033344,
  1989215207631552512,
  1989217908121600000,
  1989219561340076032,
  1989222994260459520,
  2054762977537773568,
  2054763148556324864,
  2054763278994984960,
  2054765743517683712,
  2054765985436749824,
  2054766119516065792,
  2013937721259188224,
  2013941568178348032,
  2027627503281012738,
  2030882863179640834,
  2045059229643231232,
  2030921822869753856,
  1995308964197351424,
  2044951648310611968,
  1995309502699847680,
  1995309610560569344,
  1998198076725465088,
  2069231849726746624,
  2089603803283030100,
  2089603803283030101,
  2089603803283030102,
  2089603803283030103,
  2084839754758443022,
  2084839754758443023,
  2084839754758443100,
  2089603803283030017,
  2084839754758444112,
  2084839754758444113,
  2084839754758444114,
  1895276545112137728,
  1898640425510944768,
  1815269040248680448,
  1843175084114989056,
  2056977339392446464,
  2061349505462431744,
  2069321753662435328,
  1826796950109302784,
  2081940797192146944,
  2084835526749016064,
  1939575079885680640,
  1952712434800721920,
  1957769199397466112,
  2081935430404018176,
  2084839754758443019,
  1899343606213890048,
  1899632110634201088,
  1899728737571184640,
  1900388286495895553,
  1900388286495895554,
  1900388286495895555,
  2065270576236650496,
  2009896348110639104,
  2032614834809495552,
  2092795171945959424,
  1900717561041661952,
  1915359825588908032,
  1915359937178365952,
  1914956239140704256,
  1937395015855321088,
  1937395137574023168,
  1937395295036583936,
  1826802367254245376,
  1852592939696189440,
  2081937529917411328,
  1843116376118525952,
  2035164005093990400,
  2073950983397662720,
  2084839754758444111,
  1912448605734408192,
  2035164840158945280,
  2035165105440284672,
  2035165278899920896,
  2035165401038053376,
  1912448789415563264,
  1912450291093835776,
  1912703366136131584,
  1912703456804401152,
  1912703573322166272,
  2056977848488677376,
  2056978012183973888,
  2057279140662628352,
  2057279520163254272,
  2045059787951230976,
  2045060070416633856,
  2073951497845825536,
  2073952028043599872,
  2073952232767578112,
  2073952406051053568,
  1843176420223111168,
  1843178762276327424,
  1864486097384873984,
  1895373324461531136,
  1895391653783920640,
  2069322793912741888,
  2069323720342220800,
  2069323943714074624,
  2074039716118265856,
  2074040174920597504,
  2074040311868817408,
  2061349940927655936,
  2061350270994214912,
  2061642690181251072,
  2061642855457800192,
  2092794962201399296
);

-- 1) 整体覆盖更新
UPDATE sys_menu SET request_path = '/co/document/detail/**,/co/publicDoc/detail/**,/workflow/v2/re/model/**,/workflow/v1/execution/**,/co/conference/**,/co/conference/template/**,/co/common/type/**,/co/plan/manage/detail/**,/co/task/manage/detail/**,/co/template/**,/co/task/tag/**,/form/custom/**,/form/custom/apply/**,/app/workflow/v1/execution/**' WHERE menu_id = 1;
UPDATE sys_menu SET request_path = '/system/productAttribute/detail/**,/product/base/detail/**,/product/industry/page,/product/atlas/page,/product/handbook/list,/report/purchase/list,/report/productSales/list,/bom/page,/app/product/detail/**' WHERE menu_id = 2;
UPDATE sys_menu SET request_path = '/bp/supplier/archives/get/**,/bp/carrier/archives/get/**,/bp/dealings/archives/get/**,/bp/category/**,/report/purchase/supplier/**' WHERE menu_id = 3;
UPDATE sys_menu SET request_path = '/crm/custom/base/detail/**,/crm/conflict/page,/crm/custom/base/recycle/page,/crm/private/deal,/crm/custom/base/followup/record/page,/crm/favourite/page,/crm/conflict/config,/crm/duplicate/group,/report/crm/distribution/analysis,/report/crm/follow/up/analysis,/report/crm/deal/analysis,/app/crm/detail/**,/app/crm/conflict/page,/app/crm/follow/up/record/page' WHERE menu_id = 5;
UPDATE sys_menu SET request_path = '/mail/**,/mail/account/**,/mail/sign/**,/mail/template/**,/mail/setting/**' WHERE menu_id = 6;
UPDATE sys_menu SET request_path = '/biz/inquiry/list,/biz/quotation/get/**,/biz/export/order/base/detail/**,/biz/domestic_order/detail/**,/biz/inq/sale/detail/**,/biz/sale/order/change/domestic/detail/**,/report/saleType/statistic,/export/order/analysis/statistic,/domestic/sales/order/analysis/statistic,/sale/quotation/analysis/report,/biz/quota/overview,/biz/quota/detail,/biz/ecommerce/order/detail/**' WHERE menu_id = 7;
UPDATE sys_menu SET request_path = '/wms/declaration/documents/detail/**,/wms/invoice/detail/**,/wms/settlement/detail/**,/wms/express/trans/detail/**' WHERE menu_id = 8;
UPDATE sys_menu SET request_path = '/wms/other/entry/detail/**,/biz/arrival_warn/get/**,/wms/entry/detail/**,/pm/entry/**,/pm/return/entry/detail/**,/pm/outsourcing/entry/**,/wms/sale/return/entry/detail/**,/wms/inv/list,/wms/take_stock/plan/get/**,/wms/take_stock/get/**,/wms/transfer/out/page/todo,/wms/transfer/out/page/done,/wms/transfer/out/detail/**,/wms/inv-warning/detail,/wms/inv-warning/statistical/list,/wms/other/outbound/detail/**,/wms/packing/detail/**,/wms/outbound/detail/**,/pm/requisition/detail,/pm/outsourcing/outbound/detail/**,/pm/outsourcing/packing/detail/**,/wms/return/outbound/detail/**,/wms/ecommerce/outbound/detail/**,/app/wms/entry/detail/**,/app/wms/other/entry/detail/**,/app/wms/other/outbound/detail/**,/app/wms/packing/detail/**,/app/wms/inv/list' WHERE menu_id = 9;
UPDATE sys_menu SET request_path = '/fms/fmsCollectionClaim/detail/**,/fms/foreign/exchange/bill/detail/**,/fms/received/detail/**,/fms/other/receipt/detail/**,/fms/expense/apply/detail/**,/fms/expense/apply/travel/detail/**,/fms/borrow_money/get/**,/fms/repayment/get/**,/fms/output/invoice/detail/**,/fms/input/invoice/detail/**,/fms/invoicing/application/detail/**,/fms/invoiceNotification/detail/**,/fms/invoiceStub/detail/**,/fms/refund/apply/get/**,/fms/payment_apply/get/**,/fms/other/payment/receipt/detail/**,/fms/payment/get/**,/fms/reconciliation/list,/fms/inventory/page,/fms/outboundReconciliation/list,/fms/sale/reconciliation/page,/fms/sales/reconciliation/list,/fms/purchase/reconciliation/list,/system/contract/detail/**,/fms/contract/business/catagory,/fms/contract/administrative/catagory,/fms/contract/commercial/catagory' WHERE menu_id = 10;
UPDATE sys_menu SET request_path = '/hr/perf/indicator/detail/**,/hr/perf/examination/rule/get/**,/hr/scheme/get/**,/hr/perf/evaluation/detail/**,/hr/review/get/**,/hr/recruit/get/**,/hr/resume/get/**,/hr/interview/get/**,/hr/talent/file/get/**,/hr/offer/letter/get/**,/hr/employee/file/detail/**,/hr/employee/param/detail/**,/hr/employee/relation/transfer/**,/hr/employee/relation/leave/**,/hr/employee/relation/onboard/detail/**,/hr/employee/relation/regular/apply/detail/**,/user/post/hr/detail/**,/hr/gradeLevel/detail/**,/hr/postSeq/**,/hr/gradeChannel/**,/hr/gradeStandard/detail/**,/hr/gradePostStandard/detail/**,/hr/gradeArchive/detail/**,/hr/gradeApplication/**,/hr/gradeEvaluation/**,/hr/gradeSetting/get/**' WHERE menu_id = 11;
UPDATE sys_menu SET request_path = '/report/fms/collectionClaim/**,/report/sale/profit/**,/report/crm/operation/**,/report/biz/sale/**,/report/crm/source/**,/report/crm/distribution/**,/report/crm/followUp/**,/report/crm/type/statistic/**,/report/supplyChain/statistic/**' WHERE menu_id = 13;
UPDATE sys_menu SET request_path = '/user/detail/**,/user/dept/detail/**,/user/post/detail/**,/user/role/detail/**,/user/org/detail/**,/system/baseData/**,/system/area/**,/system/rate/**,/files/manage/**,/system/brand/**,/system/bankAccount/**,/system/orderClause/**,/system/auxiliary/**,/system/meteringUnit/**,/system/warehouse/**,/system/warehouse/position/**,/system/codeRule/**,/system/batchNumberRule/**,/system/print/**,/co/workTime/**,/system/hs/**,/system/param/**,/user/menu/**,/bp/supplier/archives/auth/check/detail/**,/product/base/auth/check/detail/**,/crm/custom/base/detail/**,/crm/custom/base/auth/check/detail/**,/wms/inv/list,/wms/inv-warning/detail,/wms/inv-warning/statistical/list,/message/record/**,/user/sysLoginLog/**,/user/sysSecurityPolicy/**,/user/dingtalk/org/detail/**,/wecom/**,/user/dingtalk/org/detail/**,/wecom/**,/risk/event/page,/risk/analysis/page,/risk/module/page,/risk/whitelist/page,/risk/override/page,/risk/captcha/page,/risk/usage/page,/app/crm/detail/**,/app/product/detail/**,/app/wms/inv/list' WHERE menu_id = 16;
UPDATE sys_menu SET request_path = '/wms/other/entry/detail/**,/app/wms/other/entry/detail/**' WHERE menu_id = 1654299034910900226;
UPDATE sys_menu SET request_path = '/pm/entry/**' WHERE menu_id = 1943558170154840064;
UPDATE sys_menu SET request_path = '/pm/return/entry/detail/**' WHERE menu_id = 1947139686979706880;
UPDATE sys_menu SET request_path = '/pm/outsourcing/entry/**' WHERE menu_id = 1953657509464154112;
UPDATE sys_menu SET request_path = '/report/purchase/list' WHERE menu_id = 1847088106097442816;
UPDATE sys_menu SET request_path = '/report/productSales/list' WHERE menu_id = 1847182961592950784;
UPDATE sys_menu SET request_path = '/export/order/analysis/statistic' WHERE menu_id = 1851861380966670336;
UPDATE sys_menu SET request_path = '/domestic/sales/order/analysis/statistic' WHERE menu_id = 1851862066106228736;
UPDATE sys_menu SET request_path = '/report/purchase/order/analysis' WHERE menu_id = 1910496897832312832;
UPDATE sys_menu SET request_path = '/report/purchase/execute/order,/report/purchase/execute/pay' WHERE menu_id = 1914154817895882752;
UPDATE sys_menu SET request_path = '/report/purchase/supplier/**' WHERE menu_id = 1914957085630943232;
UPDATE sys_menu SET request_path = '/sale/quotation/analysis/report' WHERE menu_id = 1922172782280937472;
UPDATE sys_menu SET request_path = '/fms/fmsCollectionClaim/detail/**,/fms/foreign/exchange/bill/detail/**,/fms/received/detail/**,/fms/other/receipt/detail/**' WHERE menu_id = 1662028190159409154;
UPDATE sys_menu SET request_path = '/fms/expense/apply/detail/**,/fms/expense/apply/travel/detail/**,/fms/borrow_money/get/**,/fms/repayment/get/**' WHERE menu_id = 1668154455753584641;
UPDATE sys_menu SET request_path = '/fms/output/invoice/detail/**,/fms/input/invoice/detail/**,/fms/invoicing/application/detail/**,/fms/invoiceNotification/detail/**,/fms/invoiceStub/detail/**' WHERE menu_id = 1668420618866036738;
UPDATE sys_menu SET request_path = '/fms/refund/apply/get/**,/fms/payment_apply/get/**,/fms/other/payment/receipt/detail/**,/fms/payment/get/**' WHERE menu_id = 1677157784491204610;
UPDATE sys_menu SET request_path = '/report/sale/profit/**' WHERE menu_id = 1852185730978250752;
UPDATE sys_menu SET request_path = '/biz/purchase/get/**' WHERE menu_id = 1640281163013357570;
UPDATE sys_menu SET request_path = '/biz/factory/invoice/detail/**' WHERE menu_id = 1640281223658799106;
UPDATE sys_menu SET request_path = '/biz/purchase/inquiry' WHERE menu_id = 1892085503352414208;
UPDATE sys_menu SET request_path = '/biz/inventory/reminder/detail/**' WHERE menu_id = 1909787903553626112;
UPDATE sys_menu SET request_path = '/biz/purchase/todo/inquiry' WHERE menu_id = 1943201731920363520;
UPDATE sys_menu SET request_path = '/report/purchase/execute/order' WHERE menu_id = 1914160892133072896;
UPDATE sys_menu SET request_path = '/report/purchase/execute/pay' WHERE menu_id = 1914161031853727744;
UPDATE sys_menu SET request_path = '/wms/other/entry/detail/**,/biz/arrival_warn/get/**,/wms/entry/detail/**,/pm/entry/**,/pm/return/entry/detail/**,/pm/outsourcing/entry/**,/wms/sale/return/entry/detail/**,/app/wms/entry/detail/**,/app/wms/other/entry/detail/**' WHERE menu_id = 1643922710480478210;
UPDATE sys_menu SET request_path = '/wms/inv/list,/wms/take_stock/plan/get/**,/wms/take_stock/get/**,/wms/transfer/out/page/todo,/wms/transfer/out/page/done,/wms/transfer/out/detail/**,/wms/inv-warning/detail,/wms/inv-warning/statistical/list,/app/wms/inv/list' WHERE menu_id = 1648223921266417665;
UPDATE sys_menu SET request_path = '/wms/other/outbound/detail/**,/wms/packing/detail/**,/wms/outbound/detail/**,/pm/requisition/detail,/pm/outsourcing/outbound/detail/**,/pm/outsourcing/packing/detail/**,/wms/return/outbound/detail/**,/wms/ecommerce/outbound/detail/**,/app/wms/other/outbound/detail/**,/app/wms/packing/detail/**' WHERE menu_id = 1654722304114806786;
UPDATE sys_menu SET request_path = '/system/productAttribute/detail/**' WHERE menu_id = 1610509275554271233;
UPDATE sys_menu SET request_path = '/system/productAttribute/detail/**,/product/base/detail/**,/product/industry/page,/product/atlas/page,/product/handbook/list,/app/product/detail/**' WHERE menu_id = 1645229920859488257;
UPDATE sys_menu SET request_path = '/product/base/detail/**,/app/product/detail/**' WHERE menu_id = 1645230209683456001;
UPDATE sys_menu SET request_path = '/product/industry/page' WHERE menu_id = 1645230753969897473;
UPDATE sys_menu SET request_path = '/report/purchase/list,/report/productSales/list' WHERE menu_id = 1866713915590275072;
UPDATE sys_menu SET request_path = '/bom/page' WHERE menu_id = 1939573666568810496;
UPDATE sys_menu SET request_path = '/wms/other/outbound/detail/**,/app/wms/other/outbound/detail/**' WHERE menu_id = 1654299096802050050;
UPDATE sys_menu SET request_path = '/wms/packing/detail/**,/app/wms/packing/detail/**' WHERE menu_id = 1654722767358906369;
UPDATE sys_menu SET request_path = '/wms/outbound/detail/**' WHERE menu_id = 1654722847193288706;
UPDATE sys_menu SET request_path = '/pm/requisition/detail' WHERE menu_id = 1943592819042656256;
UPDATE sys_menu SET request_path = '/pm/outsourcing/outbound/detail/**' WHERE menu_id = 1958514275916574720;
UPDATE sys_menu SET request_path = '/pm/outsourcing/packing/detail/**' WHERE menu_id = 1959799189978525696;
UPDATE sys_menu SET request_path = '/work/todo/pending/process,/app/work/todo/pending/process' WHERE menu_id = 1674255266468409346;
UPDATE sys_menu SET request_path = '/work/todo/sale,/app/work/todo/sale' WHERE menu_id = 1674324226194186241;
UPDATE sys_menu SET request_path = '/work/todo/supply' WHERE menu_id = 1674324654541676546;
UPDATE sys_menu SET request_path = '/work/todo/quality,/app/work/todo/quality' WHERE menu_id = 1674325029571174402;
UPDATE sys_menu SET request_path = '/work/todo/logistics' WHERE menu_id = 1674325382840623105;
UPDATE sys_menu SET request_path = '/work/todo/storage,/app/work/todo/storage' WHERE menu_id = 1674325821438992385;
UPDATE sys_menu SET request_path = '/work/todo/finance' WHERE menu_id = 1674326358318292993;
UPDATE sys_menu SET request_path = '/work/todo/collaborative_office' WHERE menu_id = 1787746943037308928;
UPDATE sys_menu SET request_path = '/work/todo/hr' WHERE menu_id = 1870344803574095872;
UPDATE sys_menu SET request_path = '/fms/output/invoice/detail/**' WHERE menu_id = 1668421750992572417;
UPDATE sys_menu SET request_path = '/fms/input/invoice/detail/**' WHERE menu_id = 1668783145923457025;
UPDATE sys_menu SET request_path = '/fms/invoicing/application/detail/**' WHERE menu_id = 1674610154298281985;
UPDATE sys_menu SET request_path = '/fms/invoiceNotification/detail/**' WHERE menu_id = 1674610907674972162;
UPDATE sys_menu SET request_path = '/fms/expense/apply/detail/**' WHERE menu_id = 1668154550217699329;
UPDATE sys_menu SET request_path = '/fms/expense/apply/travel/detail/**' WHERE menu_id = 1668154633906647041;
UPDATE sys_menu SET request_path = '/fms/borrow_money/get/**' WHERE menu_id = 1668901189966462977;
UPDATE sys_menu SET request_path = '/fms/repayment/get/**' WHERE menu_id = 1668901509605982210;
UPDATE sys_menu SET request_path = '/report/crm/distribution/analysis' WHERE menu_id = 1915305783307374592;
UPDATE sys_menu SET request_path = '/report/crm/follow/up/analysis' WHERE menu_id = 1915686104045551616;
UPDATE sys_menu SET request_path = '/report/crm/deal/analysis' WHERE menu_id = 1922832683856666624;
UPDATE sys_menu SET request_path = '/work/todo/pending/process,/work/todo/sale,/work/todo/supply,/work/todo/quality,/work/todo/logistics,/work/todo/storage,/work/todo/finance,/work/todo/collaborative_office,/work/todo/hr,/work/todo,/app/work/todo,/app/work/todo/pending/process,/app/work/todo/sale,/app/work/todo/quality,/app/work/todo/storage' WHERE menu_id = 1674243161937760258;
UPDATE sys_menu SET request_path = '/work/month/order/collection/top' WHERE menu_id = 1803372320339984384;
UPDATE sys_menu SET request_path = '/fms/fmsCollectionClaim/getPublishList' WHERE menu_id = 1803372727304912896;
UPDATE sys_menu SET request_path = '/crm/custom/base/detail/**,/app/crm/detail/**' WHERE menu_id = 1610832702581583874;
UPDATE sys_menu SET request_path = '/crm/custom/base/detail/**,/app/crm/detail/**' WHERE menu_id = 1610836652961640450;
UPDATE sys_menu SET request_path = '/crm/custom/base/detail/**,/app/crm/detail/**' WHERE menu_id = 1610836801075097602;
UPDATE sys_menu SET request_path = '/system/baseData/**' WHERE menu_id = 1631179373935751169;
UPDATE sys_menu SET request_path = '/system/area/**' WHERE menu_id = 1631244446814449666;
UPDATE sys_menu SET request_path = '/files/manage/**' WHERE menu_id = 1792462844999467008;
UPDATE sys_menu SET request_path = '/biz/supply/plan/get/**' WHERE menu_id = 1833744329802645504;
UPDATE sys_menu SET request_path = '/biz/purchase/get/**,/biz/factory/invoice/detail/**,/biz/purchase/inquiry,/biz/inventory/reminder/detail/**,/biz/purchase/todo/inquiry,/biz/inq/pur/detail/**,/biz/purchase/order/change/get/**' WHERE menu_id = 71;
UPDATE sys_menu SET request_path = '/biz/supply/plan/get/**' WHERE menu_id = 111;
UPDATE sys_menu SET request_path = '/wms/in/inspection/detail/**,/wms/out/inspection/detail/**' WHERE menu_id = 1640281828401938433;
UPDATE sys_menu SET request_path = '/biz/production/detail/**' WHERE menu_id = 1895274025987194880;
UPDATE sys_menu SET request_path = '/report/purchase/order/analysis,/report/purchase/execute/order,/report/purchase/execute/pay' WHERE menu_id = 1910496827732910080;
UPDATE sys_menu SET request_path = '/pm/outsourcing/order/detail/**,/pm/outsourcing/issue/detail/**' WHERE menu_id = 1955470751017033728;
UPDATE sys_menu SET request_path = '/ad/apply/**' WHERE menu_id = 1881000000011;
UPDATE sys_menu SET request_path = '/ad/apply/channel-cards/**' WHERE menu_id = 1881000000012;
UPDATE sys_menu SET request_path = '/ad/consumption/**' WHERE menu_id = 1881000000013;
UPDATE sys_menu SET request_path = '/co/conference/template/**' WHERE menu_id = 1893934151581634560;
UPDATE sys_menu SET request_path = '/co/common/type/**' WHERE menu_id = 1893935860454330368;
UPDATE sys_menu SET request_path = '/hr/perf/indicator/detail/**' WHERE menu_id = 1815290464929673216;
UPDATE sys_menu SET request_path = '/hr/perf/examination/rule/get/**' WHERE menu_id = 1815290737219694592;
UPDATE sys_menu SET request_path = '/hr/scheme/get/**' WHERE menu_id = 1821738489222762496;
UPDATE sys_menu SET request_path = '/hr/perf/evaluation/detail/**' WHERE menu_id = 1825718583675146240;
UPDATE sys_menu SET request_path = '/hr/review/get/**' WHERE menu_id = 1826499494817480704;
UPDATE sys_menu SET request_path = '/co/plan/manage/detail/**' WHERE menu_id = 1938407727366262784;
UPDATE sys_menu SET request_path = '/co/plan/manage/detail/**' WHERE menu_id = 1938408268431478784;
UPDATE sys_menu SET request_path = '/co/plan/manage/detail/**' WHERE menu_id = 1938408533045923840;
UPDATE sys_menu SET request_path = '/co/plan/manage/detail/**' WHERE menu_id = 1938408620027400192;
UPDATE sys_menu SET request_path = '/crm/custom/base/detail/**,/app/crm/detail/**' WHERE menu_id = 1610829582925377538;
UPDATE sys_menu SET request_path = '/crm/conflict/page,/crm/custom/base/recycle/page,/crm/private/deal,/crm/custom/base/followup/record/page,/crm/favourite/page,/crm/conflict/config,/crm/duplicate/group,/app/crm/conflict/page,/app/crm/follow/up/record/page' WHERE menu_id = 1610830391759155202;
UPDATE sys_menu SET request_path = '/report/crm/distribution/analysis,/report/crm/follow/up/analysis,/report/crm/deal/analysis' WHERE menu_id = 1914234087368384512;
UPDATE sys_menu SET request_path = '/wms/transfer/out/page/todo' WHERE menu_id = 1677561684181221378;
UPDATE sys_menu SET request_path = '/wms/transfer/out/page/done' WHERE menu_id = 1677561771636654081;
UPDATE sys_menu SET request_path = '/wms/inv/list,/app/wms/inv/list' WHERE menu_id = 1648223995836948481;
UPDATE sys_menu SET request_path = '/wms/take_stock/plan/get/**' WHERE menu_id = 1654722517818789890;
UPDATE sys_menu SET request_path = '/wms/take_stock/get/**' WHERE menu_id = 1654722960376582146;
UPDATE sys_menu SET request_path = '/wms/transfer/out/page/todo,/wms/transfer/out/page/done,/wms/transfer/out/detail/**' WHERE menu_id = 1663008436351938562;
UPDATE sys_menu SET request_path = '/bp/supplier/archives/auth/check/detail/**' WHERE menu_id = 1803357280371146752;
UPDATE sys_menu SET request_path = '/product/base/auth/check/detail/**' WHERE menu_id = 1803357842558877696;
UPDATE sys_menu SET request_path = '/crm/custom/base/detail/**,/crm/custom/base/auth/check/detail/**,/app/crm/detail/**' WHERE menu_id = 1803357982669602816;
UPDATE sys_menu SET request_path = '/wms/inv/list,/wms/inv-warning/detail,/wms/inv-warning/statistical/list,/app/wms/inv/list' WHERE menu_id = 1803358130313297920;
UPDATE sys_menu SET request_path = '/crm/conflict/page' WHERE menu_id = 1646062441889763331;
UPDATE sys_menu SET request_path = '/workflow/v2/re/model/**' WHERE menu_id = 1641359261175017474;
UPDATE sys_menu SET request_path = '/workflow/v1/execution/**,/app/workflow/v1/execution/**' WHERE menu_id = 1676067255512076290;
UPDATE sys_menu SET request_path = '/workflow/v1/execution/**,/app/workflow/v1/execution/**' WHERE menu_id = 1676067378187079681;
UPDATE sys_menu SET request_path = '/workflow/v1/execution/**,/app/workflow/v1/execution/**' WHERE menu_id = 1676067498223865857;
UPDATE sys_menu SET request_path = '/biz/production/detail/**' WHERE menu_id = 1640281416953298946;
UPDATE sys_menu SET request_path = '/biz/after_sales/detail/**' WHERE menu_id = 1668149724675084289;
UPDATE sys_menu SET request_path = '/biz/return/sale/detail/**' WHERE menu_id = 1668150606863101953;
UPDATE sys_menu SET request_path = '/biz/return/purchase/detail/**' WHERE menu_id = 1669597519193923585;
UPDATE sys_menu SET request_path = '/biz/return/production/detail/**' WHERE menu_id = 1669597720558264322;
UPDATE sys_menu SET request_path = '/biz/after_sales/detail/**,/biz/return/sale/detail/**,/biz/return/purchase/detail/**,/biz/return/production/detail/**' WHERE menu_id = 1668149541132341249;
UPDATE sys_menu SET request_path = '/co/document/detail/**' WHERE menu_id = 1675035712731410434;
UPDATE sys_menu SET request_path = '/wms/declaration/documents/detail/**' WHERE menu_id = 1654035172572393473;
UPDATE sys_menu SET request_path = '/wms/invoice/detail/**' WHERE menu_id = 1654035586843799553;
UPDATE sys_menu SET request_path = '/wms/settlement/detail/**' WHERE menu_id = 1661986653494214658;
UPDATE sys_menu SET request_path = '/wms/express/trans/detail/**' WHERE menu_id = 1664097400281387010;
UPDATE sys_menu SET request_path = '/wms/declaration/documents/detail/**,/wms/invoice/detail/**,/wms/settlement/detail/**,/wms/express/trans/detail/**' WHERE menu_id = 1654034890354454530;
UPDATE sys_menu SET request_path = '/user/detail/**,/user/dept/detail/**,/user/post/detail/**,/user/role/detail/**,/user/org/detail/**' WHERE menu_id = 17;
UPDATE sys_menu SET request_path = '/system/baseData/**,/system/area/**,/system/rate/**,/files/manage/**' WHERE menu_id = 18;
UPDATE sys_menu SET request_path = '/system/brand/**,/system/bankAccount/**,/system/orderClause/**,/system/auxiliary/**,/system/meteringUnit/**,/system/warehouse/**,/system/warehouse/position/**,/system/codeRule/**,/system/batchNumberRule/**,/system/print/**,/co/workTime/**,/system/hs/**' WHERE menu_id = 19;
UPDATE sys_menu SET request_path = '/system/param/**,/user/menu/**,/bp/supplier/archives/auth/check/detail/**,/product/base/auth/check/detail/**,/crm/custom/base/detail/**,/crm/custom/base/auth/check/detail/**,/wms/inv/list,/wms/inv-warning/detail,/wms/inv-warning/statistical/list,/app/crm/detail/**,/app/product/detail/**,/app/wms/inv/list' WHERE menu_id = 20;
UPDATE sys_menu SET request_path = '/biz/after_sales/detail/**,/biz/return/sale/detail/**,/biz/return/purchase/detail/**,/biz/return/production/detail/**' WHERE menu_id = 74;
UPDATE sys_menu SET request_path = '/biz/purchase/get/**,/biz/factory/invoice/detail/**,/biz/purchase/inquiry,/biz/inventory/reminder/detail/**,/biz/purchase/todo/inquiry,/biz/inq/pur/detail/**,/biz/purchase/order/change/get/**,/biz/supply/plan/get/**,/wms/in/inspection/detail/**,/wms/out/inspection/detail/**,/biz/production/detail/**,/report/purchase/order/analysis,/report/purchase/execute/order,/report/purchase/execute/pay,/pm/outsourcing/order/detail/**,/pm/outsourcing/issue/detail/**' WHERE menu_id = 112;
UPDATE sys_menu SET request_path = '/message/record/**,/app/message/record/**' WHERE menu_id = 1641358861462040578;
UPDATE sys_menu SET request_path = '/message/record/**,/app/message/record/**' WHERE menu_id = 1641359167323271170;
UPDATE sys_menu SET request_path = '/biz/inquiry/list' WHERE menu_id = 1640280389818580993;
UPDATE sys_menu SET request_path = '/biz/quotation/get/**' WHERE menu_id = 1640280474858094593;
UPDATE sys_menu SET request_path = '/biz/export/order/base/detail/**' WHERE menu_id = 1640280574317625346;
UPDATE sys_menu SET request_path = '/biz/domestic_order/detail/**' WHERE menu_id = 1640280677807882242;
UPDATE sys_menu SET request_path = '/biz/inquiry/list,/biz/quotation/get/**,/biz/export/order/base/detail/**,/biz/domestic_order/detail/**,/biz/inq/sale/detail/**,/biz/sale/order/change/domestic/detail/**' WHERE menu_id = 1640280188538126338;
UPDATE sys_menu SET request_path = '/co/document/detail/**,/co/publicDoc/detail/**' WHERE menu_id = 1608721483884199937;
UPDATE sys_menu SET request_path = '/workflow/v2/re/model/**,/workflow/v1/execution/**,/app/workflow/v1/execution/**' WHERE menu_id = 1676066997801455618;
UPDATE sys_menu SET request_path = '/bp/supplier/archives/get/**' WHERE menu_id = 1643080767392010242;
UPDATE sys_menu SET request_path = '/bp/carrier/archives/get/**' WHERE menu_id = 1643081395094769666;
UPDATE sys_menu SET request_path = '/bp/dealings/archives/get/**' WHERE menu_id = 1643081585813966850;
UPDATE sys_menu SET request_path = '/bp/supplier/archives/get/**,/bp/carrier/archives/get/**,/bp/dealings/archives/get/**,/bp/category/**' WHERE menu_id = 1643081987682816001;
UPDATE sys_menu SET request_path = '/system/brand/**' WHERE menu_id = 1610476370920624129;
UPDATE sys_menu SET request_path = '/system/bankAccount/**' WHERE menu_id = 1610480052479348737;
UPDATE sys_menu SET request_path = '/system/orderClause/**' WHERE menu_id = 1610514044646948865;
UPDATE sys_menu SET request_path = '/system/auxiliary/**' WHERE menu_id = 1610516955422621698;
UPDATE sys_menu SET request_path = '/system/meteringUnit/**' WHERE menu_id = 1610520911402074113;
UPDATE sys_menu SET request_path = '/system/warehouse/**' WHERE menu_id = 1610531223945707521;
UPDATE sys_menu SET request_path = '/system/warehouse/position/**' WHERE menu_id = 1610549196240531458;
UPDATE sys_menu SET request_path = '/system/codeRule/**' WHERE menu_id = 1610558093722464258;
UPDATE sys_menu SET request_path = '/system/batchNumberRule/**' WHERE menu_id = 1610571387053092865;
UPDATE sys_menu SET request_path = '/system/print/**' WHERE menu_id = 1634072085795213313;
UPDATE sys_menu SET request_path = '/fms/refund/apply/get/**' WHERE menu_id = 1677158089752649730;
UPDATE sys_menu SET request_path = '/fms/payment_apply/get/**' WHERE menu_id = 1677558666807312386;
UPDATE sys_menu SET request_path = '/fms/other/payment/receipt/detail/**' WHERE menu_id = 1681844983347515394;
UPDATE sys_menu SET request_path = '/fms/fmsCollectionClaim/detail/**' WHERE menu_id = 1662028521278738434;
UPDATE sys_menu SET request_path = '/fms/foreign/exchange/bill/detail/**' WHERE menu_id = 1664814819585495041;
UPDATE sys_menu SET request_path = '/fms/received/detail/**' WHERE menu_id = 1670763966620676098;
UPDATE sys_menu SET request_path = '/fms/other/receipt/detail/**' WHERE menu_id = 1681844491473096706;
UPDATE sys_menu SET request_path = '/ad/apply/**,/ad/apply/channel-cards/**,/ad/consumption/**' WHERE menu_id = 1881000000001;
UPDATE sys_menu SET request_path = '/mail/**' WHERE menu_id = 1631121699362881538;
UPDATE sys_menu SET request_path = '/user/detail/**' WHERE menu_id = 1608736372090515457;
UPDATE sys_menu SET request_path = '/user/dept/detail/**' WHERE menu_id = 1610181847795384322;
UPDATE sys_menu SET request_path = '/user/post/detail/**' WHERE menu_id = 1610187716616536066;
UPDATE sys_menu SET request_path = '/user/role/detail/**' WHERE menu_id = 1610440707198185474;
UPDATE sys_menu SET request_path = '/user/org/detail/**' WHERE menu_id = 1640613279764905985;
UPDATE sys_menu SET request_path = '/system/param/**' WHERE menu_id = 1634073403431620610;
UPDATE sys_menu SET request_path = '/user/menu/**' WHERE menu_id = 1674014995256860674;
UPDATE sys_menu SET request_path = '/wms/in/inspection/detail/**' WHERE menu_id = 1640281896987197441;
UPDATE sys_menu SET request_path = '/work/todo/pending/process,/work/todo/sale,/work/todo/supply,/work/todo/quality,/work/todo/logistics,/work/todo/storage,/work/todo/finance,/work/todo/collaborative_office,/work/todo/hr,/work/todo,/work/day/order/collection/dailyReport,/work/month/order/collection/top,/fms/fmsCollectionClaim/getPublishList,/app/work/todo,/app/work/todo/pending/process,/app/work/todo/sale,/app/work/todo/quality,/app/work/todo/storage' WHERE menu_id = 1674242802385244162;
UPDATE sys_menu SET request_path = '/biz/arrival_warn/get/**' WHERE menu_id = 1732707358027112448;
UPDATE sys_menu SET request_path = '/wms/entry/detail/**,/app/wms/entry/detail/**' WHERE menu_id = 1736944218144276480;
UPDATE sys_menu SET request_path = '/user/sysLoginLog/**' WHERE menu_id = 1722549609251115008;
UPDATE sys_menu SET request_path = '/user/sysSecurityPolicy/**' WHERE menu_id = 1722549949807628288;
UPDATE sys_menu SET request_path = '/report/saleType/statistic' WHERE menu_id = 1739126081545863168;
UPDATE sys_menu SET request_path = '/fms/reconciliation/list,/fms/inventory/page,/fms/outboundReconciliation/list,/fms/sale/reconciliation/page,/fms/sales/reconciliation/list,/fms/purchase/reconciliation/list' WHERE menu_id = 1696851494634041346;
UPDATE sys_menu SET request_path = '/report/fms/collectionClaim/**' WHERE menu_id = 1719171646233153536;
UPDATE sys_menu SET request_path = '/product/atlas/page' WHERE menu_id = 1719557484498554880;
UPDATE sys_menu SET request_path = '/product/handbook/list' WHERE menu_id = 1727152580878495744;
UPDATE sys_menu SET request_path = '/report/supplyChain/statistic/**' WHERE menu_id = 1734766802391113728;
UPDATE sys_menu SET request_path = '/work/day/order/collection/dailyReport' WHERE menu_id = 1689461081466847553;
UPDATE sys_menu SET request_path = '/system/rate/**' WHERE menu_id = 1724357234805092352;
UPDATE sys_menu SET request_path = '/co/conference/**' WHERE menu_id = 1777617864514506752;
UPDATE sys_menu SET request_path = '/crm/custom/base/detail/**,/app/crm/detail/**' WHERE menu_id = 1737667372875595776;
UPDATE sys_menu SET request_path = '/crm/custom/base/recycle/page' WHERE menu_id = 1685820161049300994;
UPDATE sys_menu SET request_path = '/crm/private/deal' WHERE menu_id = 1737674685650862080;
UPDATE sys_menu SET request_path = '/co/task/manage/detail/**' WHERE menu_id = 1777642055796215808;
UPDATE sys_menu SET request_path = '/co/template/**' WHERE menu_id = 1784777239087775744;
UPDATE sys_menu SET request_path = '/report/crm/source/**' WHERE menu_id = 1714516176415395840;
UPDATE sys_menu SET request_path = '/report/crm/distribution/**' WHERE menu_id = 1714516378832506880;
UPDATE sys_menu SET request_path = '/report/crm/followUp/**' WHERE menu_id = 1734765741861347328;
UPDATE sys_menu SET request_path = '/report/crm/type/statistic/**' WHERE menu_id = 1736564095209472000;
UPDATE sys_menu SET request_path = '/report/fms/collectionClaim/**,/report/sale/profit/**' WHERE menu_id = 1696851996918722565;
UPDATE sys_menu SET request_path = '/report/crm/operation/**,/report/biz/sale/**' WHERE menu_id = 1696851996918722568;
UPDATE sys_menu SET request_path = '/report/crm/source/**,/report/crm/distribution/**,/report/crm/followUp/**,/report/crm/type/statistic/**' WHERE menu_id = 1714515866364055552;
UPDATE sys_menu SET request_path = '/report/supplyChain/statistic/**' WHERE menu_id = 1734766127175278592;
UPDATE sys_menu SET request_path = '/crm/custom/base/detail/**,/app/crm/detail/**' WHERE menu_id = 1737667492241293312;
UPDATE sys_menu SET request_path = '/crm/custom/base/detail/**,/app/crm/detail/**' WHERE menu_id = 1737674335715885056;
UPDATE sys_menu SET request_path = '/crm/custom/base/detail/**,/app/crm/detail/**' WHERE menu_id = 1737674617900269568;
UPDATE sys_menu SET request_path = '/crm/custom/base/detail/**,/app/crm/detail/**' WHERE menu_id = 1737674737542791168;
UPDATE sys_menu SET request_path = '/co/publicDoc/detail/**' WHERE menu_id = 1726520518403907585;
UPDATE sys_menu SET request_path = '/user/sysLoginLog/**,/user/sysSecurityPolicy/**' WHERE menu_id = 1722549184611389440;
UPDATE sys_menu SET request_path = '/report/saleType/statistic,/export/order/analysis/statistic,/domestic/sales/order/analysis/statistic,/sale/quotation/analysis/report' WHERE menu_id = 1739125354253549568;
UPDATE sys_menu SET request_path = '/report/crm/operation/**' WHERE menu_id = 1696851996918722569;
UPDATE sys_menu SET request_path = '/report/biz/sale/**' WHERE menu_id = 1732667210530906112;
UPDATE sys_menu SET request_path = '/co/conference/**,/co/conference/template/**,/co/common/type/**' WHERE menu_id = 1777617676089593856;
UPDATE sys_menu SET request_path = '/co/plan/manage/detail/**' WHERE menu_id = 1777641140074795008;
UPDATE sys_menu SET request_path = '/co/task/manage/detail/**,/co/template/**,/co/task/tag/**' WHERE menu_id = 1777641203543003136;
UPDATE sys_menu SET request_path = '/fms/reconciliation/list' WHERE menu_id = 1696851996918722562;
UPDATE sys_menu SET request_path = '/fms/inventory/page' WHERE menu_id = 1780506752947740672;
UPDATE sys_menu SET request_path = '/fms/outboundReconciliation/list' WHERE menu_id = 1781239618325331968;
UPDATE sys_menu SET request_path = '/fms/payment/get/**' WHERE menu_id = 1689461081466847316;
UPDATE sys_menu SET request_path = '/bp/supplier/archives/auth/check/detail/**,/product/base/auth/check/detail/**,/crm/custom/base/detail/**,/crm/custom/base/auth/check/detail/**,/wms/inv/list,/wms/inv-warning/detail,/wms/inv-warning/statistical/list,/app/crm/detail/**,/app/product/detail/**,/app/wms/inv/list' WHERE menu_id = 1745392494241738752;
UPDATE sys_menu SET request_path = '/wms/out/inspection/detail/**' WHERE menu_id = 1653946128991633410;
UPDATE sys_menu SET request_path = '/ad/apply/**,/ad/apply/channel-cards/**,/ad/consumption/**,/bo/clue/boClueBase/info/**,/bo/clue/rule/**,/bo/clue/**,/bo/clue/boClueAllocationRecords/**,/marketing/lead/aggregation/**,/edm/mail/umail/campaign/**,/edm/mail/umail/group/**,/edm/mail/umail/template/**,/edm/mail/umail/domain/**,/marketing/exhibition/**,/marketing/exhibition/mine/**,/marketing/exhibition/plan/**,/marketing/exhibition/visit/**' WHERE menu_id = 1807965066766086144;
UPDATE sys_menu SET request_path = '/wms/sale/return/entry/detail/**' WHERE menu_id = 1968490055186640897;
UPDATE sys_menu SET request_path = '/form/custom/**' WHERE menu_id = 2032620922875305984;
UPDATE sys_menu SET request_path = '/form/custom/apply/**' WHERE menu_id = 2032621246218395648;
UPDATE sys_menu SET request_path = '/system/contract/detail/**,/fms/contract/business/catagory,/fms/contract/administrative/catagory,/fms/contract/commercial/catagory' WHERE menu_id = 2054751609308794880;
UPDATE sys_menu SET request_path = '/biz/inq/pur/detail/**' WHERE menu_id = 2009897774702481408;
UPDATE sys_menu SET request_path = '/biz/purchase/order/change/get/**' WHERE menu_id = 2027203721406083072;
UPDATE sys_menu SET request_path = '/wms/return/outbound/detail/**' WHERE menu_id = 1978038333087490048;
UPDATE sys_menu SET request_path = '/wms/ecommerce/outbound/detail/**' WHERE menu_id = 2044957034006663168;
UPDATE sys_menu SET request_path = '/biz/ecommerce/order/detail/**' WHERE menu_id = 2044956074903556096;
UPDATE sys_menu SET request_path = '/biz/ecommerce/order/detail/**' WHERE menu_id = 2044956403263033344;
UPDATE sys_menu SET request_path = '/chat/account/**,/chat/**' WHERE menu_id = 1989215207631552512;
UPDATE sys_menu SET request_path = '/chat/account/**' WHERE menu_id = 1989217908121600000;
UPDATE sys_menu SET request_path = '/chat/account/**' WHERE menu_id = 1989219561340076032;
UPDATE sys_menu SET request_path = '/chat/account/**' WHERE menu_id = 1989222994260459520;
UPDATE sys_menu SET request_path = '/system/contract/detail/**' WHERE menu_id = 2054762977537773568;
UPDATE sys_menu SET request_path = '/system/contract/detail/**' WHERE menu_id = 2054763148556324864;
UPDATE sys_menu SET request_path = '/system/contract/detail/**' WHERE menu_id = 2054763278994984960;
UPDATE sys_menu SET request_path = '/fms/contract/business/catagory' WHERE menu_id = 2054765743517683712;
UPDATE sys_menu SET request_path = '/fms/contract/administrative/catagory' WHERE menu_id = 2054765985436749824;
UPDATE sys_menu SET request_path = '/fms/contract/commercial/catagory' WHERE menu_id = 2054766119516065792;
UPDATE sys_menu SET request_path = '/wms/inv-warning/detail' WHERE menu_id = 2013937721259188224;
UPDATE sys_menu SET request_path = '/wms/inv-warning/statistical/list' WHERE menu_id = 2013941568178348032;
UPDATE sys_menu SET request_path = '/crm/conflict/config' WHERE menu_id = 2027627503281012738;
UPDATE sys_menu SET request_path = '/crm/duplicate/group' WHERE menu_id = 2030882863179640834;
UPDATE sys_menu SET request_path = '/hr/employee/file/detail/**,/hr/employee/param/detail/**' WHERE menu_id = 2045059229643231232;
UPDATE sys_menu SET request_path = '/biz/sale/order/change/domestic/detail/**' WHERE menu_id = 2030921822869753856;
UPDATE sys_menu SET request_path = '/biz/quota/overview,/biz/quota/detail' WHERE menu_id = 1995308964197351424;
UPDATE sys_menu SET request_path = '/biz/ecommerce/order/detail/**' WHERE menu_id = 2044951648310611968;
UPDATE sys_menu SET request_path = '/biz/quota/overview' WHERE menu_id = 1995309502699847680;
UPDATE sys_menu SET request_path = '/biz/quota/detail' WHERE menu_id = 1995309610560569344;
UPDATE sys_menu SET request_path = '/chat/account/**,/chat/**' WHERE menu_id = 1998198076725465088;
UPDATE sys_menu SET request_path = '/fms/invoiceStub/detail/**' WHERE menu_id = 2069231849726746624;
UPDATE sys_menu SET request_path = '/risk/module/page' WHERE menu_id = 2089603803283030100;
UPDATE sys_menu SET request_path = '/risk/whitelist/page' WHERE menu_id = 2089603803283030101;
UPDATE sys_menu SET request_path = '/risk/override/page' WHERE menu_id = 2089603803283030102;
UPDATE sys_menu SET request_path = '/risk/captcha/page' WHERE menu_id = 2089603803283030103;
UPDATE sys_menu SET request_path = '/risk/event/page' WHERE menu_id = 2084839754758443022;
UPDATE sys_menu SET request_path = '/risk/analysis/page' WHERE menu_id = 2084839754758443023;
UPDATE sys_menu SET request_path = '/risk/module/page,/risk/whitelist/page,/risk/override/page,/risk/captcha/page' WHERE menu_id = 2084839754758443100;
UPDATE sys_menu SET request_path = '/risk/usage/page' WHERE menu_id = 2089603803283030017;
UPDATE sys_menu SET request_path = '/ad/apply/**' WHERE menu_id = 2084839754758444112;
UPDATE sys_menu SET request_path = '/ad/apply/channel-cards/**' WHERE menu_id = 2084839754758444113;
UPDATE sys_menu SET request_path = '/ad/consumption/**' WHERE menu_id = 2084839754758444114;
UPDATE sys_menu SET request_path = '/crm/custom/base/followup/record/page,/app/crm/follow/up/record/page' WHERE menu_id = 1895276545112137728;
UPDATE sys_menu SET request_path = '/crm/favourite/page' WHERE menu_id = 1898640425510944768;
UPDATE sys_menu SET request_path = '/hr/perf/indicator/detail/**,/hr/perf/examination/rule/get/**,/hr/scheme/get/**,/hr/perf/evaluation/detail/**,/hr/review/get/**' WHERE menu_id = 1815269040248680448;
UPDATE sys_menu SET request_path = '/hr/recruit/get/**,/hr/resume/get/**,/hr/interview/get/**,/hr/talent/file/get/**,/hr/offer/letter/get/**' WHERE menu_id = 1843175084114989056;
UPDATE sys_menu SET request_path = '/hr/employee/relation/transfer/**,/hr/employee/relation/leave/**,/hr/employee/relation/onboard/detail/**,/hr/employee/relation/regular/apply/detail/**' WHERE menu_id = 2056977339392446464;
UPDATE sys_menu SET request_path = '/user/post/hr/detail/**,/hr/gradeLevel/detail/**,/hr/postSeq/**,/hr/gradeChannel/**' WHERE menu_id = 2061349505462431744;
UPDATE sys_menu SET request_path = '/hr/gradeStandard/detail/**,/hr/gradePostStandard/detail/**,/hr/gradeArchive/detail/**,/hr/gradeApplication/**,/hr/gradeEvaluation/**,/hr/gradeSetting/get/**' WHERE menu_id = 2069321753662435328;
UPDATE sys_menu SET request_path = '/co/task/tag/**' WHERE menu_id = 1826796950109302784;
UPDATE sys_menu SET request_path = '/user/dingtalk/org/detail/**' WHERE menu_id = 2081940797192146944;
UPDATE sys_menu SET request_path = '/wecom/**' WHERE menu_id = 2084835526749016064;
UPDATE sys_menu SET request_path = '/bom/page' WHERE menu_id = 1939575079885680640;
UPDATE sys_menu SET request_path = '/pm/outsourcing/order/detail/**' WHERE menu_id = 1952712434800721920;
UPDATE sys_menu SET request_path = '/pm/outsourcing/issue/detail/**' WHERE menu_id = 1957769199397466112;
UPDATE sys_menu SET request_path = '/user/dingtalk/org/detail/**,/wecom/**,/user/dingtalk/org/detail/**,/wecom/**' WHERE menu_id = 2081935430404018176;
UPDATE sys_menu SET request_path = '/risk/event/page,/risk/analysis/page,/risk/module/page,/risk/whitelist/page,/risk/override/page,/risk/captcha/page,/risk/usage/page' WHERE menu_id = 2084839754758443019;
UPDATE sys_menu SET request_path = '/bo/clue/boClueBase/info/**' WHERE menu_id = 1899343606213890048;
UPDATE sys_menu SET request_path = '/bo/clue/boClueBase/info/**' WHERE menu_id = 1899632110634201088;
UPDATE sys_menu SET request_path = '/bo/clue/rule/**' WHERE menu_id = 1899728737571184640;
UPDATE sys_menu SET request_path = '/bo/clue/**' WHERE menu_id = 1900388286495895553;
UPDATE sys_menu SET request_path = '/bo/clue/**' WHERE menu_id = 1900388286495895554;
UPDATE sys_menu SET request_path = '/bo/clue/boClueAllocationRecords/**' WHERE menu_id = 1900388286495895555;
UPDATE sys_menu SET request_path = '/marketing/lead/aggregation/**' WHERE menu_id = 2065270576236650496;
UPDATE sys_menu SET request_path = '/biz/inq/sale/detail/**' WHERE menu_id = 2009896348110639104;
UPDATE sys_menu SET request_path = '/form/custom/**,/form/custom/apply/**' WHERE menu_id = 2032614834809495552;
UPDATE sys_menu SET request_path = '/hr/notice/page' WHERE menu_id = 2092795171945959424;
UPDATE sys_menu SET request_path = '/fms/sale/reconciliation/page' WHERE menu_id = 1900717561041661952;
UPDATE sys_menu SET request_path = '/fms/sales/reconciliation/list' WHERE menu_id = 1915359825588908032;
UPDATE sys_menu SET request_path = '/fms/purchase/reconciliation/list' WHERE menu_id = 1915359937178365952;
UPDATE sys_menu SET request_path = '/report/purchase/supplier/**' WHERE menu_id = 1914956239140704256;
UPDATE sys_menu SET request_path = '/bp/category/**' WHERE menu_id = 1937395015855321088;
UPDATE sys_menu SET request_path = '/bp/category/**' WHERE menu_id = 1937395137574023168;
UPDATE sys_menu SET request_path = '/bp/category/**' WHERE menu_id = 1937395295036583936;
UPDATE sys_menu SET request_path = '/co/workTime/**' WHERE menu_id = 1826802367254245376;
UPDATE sys_menu SET request_path = '/system/hs/**' WHERE menu_id = 1852592939696189440;
UPDATE sys_menu SET request_path = '/user/dingtalk/org/detail/**,/wecom/**,/user/dingtalk/org/detail/**,/wecom/**' WHERE menu_id = 2081937529917411328;
UPDATE sys_menu SET request_path = '/bo/clue/boClueBase/info/**,/bo/clue/rule/**,/bo/clue/**,/bo/clue/boClueAllocationRecords/**,/marketing/lead/aggregation/**' WHERE menu_id = 1843116376118525952;
UPDATE sys_menu SET request_path = '/edm/mail/umail/campaign/**,/edm/mail/umail/group/**,/edm/mail/umail/template/**,/edm/mail/umail/domain/**' WHERE menu_id = 2035164005093990400;
UPDATE sys_menu SET request_path = '/marketing/exhibition/**,/marketing/exhibition/mine/**,/marketing/exhibition/plan/**,/marketing/exhibition/visit/**' WHERE menu_id = 2073950983397662720;
UPDATE sys_menu SET request_path = '/ad/apply/**,/ad/apply/channel-cards/**,/ad/consumption/**' WHERE menu_id = 2084839754758444111;
UPDATE sys_menu SET request_path = '/mail/account/**,/mail/sign/**,/mail/template/**,/mail/setting/**' WHERE menu_id = 1912448605734408192;
UPDATE sys_menu SET request_path = '/edm/mail/umail/campaign/**' WHERE menu_id = 2035164840158945280;
UPDATE sys_menu SET request_path = '/edm/mail/umail/group/**' WHERE menu_id = 2035165105440284672;
UPDATE sys_menu SET request_path = '/edm/mail/umail/template/**' WHERE menu_id = 2035165278899920896;
UPDATE sys_menu SET request_path = '/edm/mail/umail/domain/**' WHERE menu_id = 2035165401038053376;
UPDATE sys_menu SET request_path = '/mail/account/**' WHERE menu_id = 1912448789415563264;
UPDATE sys_menu SET request_path = '/mail/sign/**' WHERE menu_id = 1912450291093835776;
UPDATE sys_menu SET request_path = '/mail/template/**' WHERE menu_id = 1912703366136131584;
UPDATE sys_menu SET request_path = '/mail/setting/**' WHERE menu_id = 1912703456804401152;
UPDATE sys_menu SET request_path = '/mail/setting/**' WHERE menu_id = 1912703573322166272;
UPDATE sys_menu SET request_path = '/hr/employee/relation/transfer/**' WHERE menu_id = 2056977848488677376;
UPDATE sys_menu SET request_path = '/hr/employee/relation/leave/**' WHERE menu_id = 2056978012183973888;
UPDATE sys_menu SET request_path = '/hr/employee/relation/onboard/detail/**' WHERE menu_id = 2057279140662628352;
UPDATE sys_menu SET request_path = '/hr/employee/relation/regular/apply/detail/**' WHERE menu_id = 2057279520163254272;
UPDATE sys_menu SET request_path = '/hr/employee/file/detail/**' WHERE menu_id = 2045059787951230976;
UPDATE sys_menu SET request_path = '/hr/employee/param/detail/**' WHERE menu_id = 2045060070416633856;
UPDATE sys_menu SET request_path = '/marketing/exhibition/**' WHERE menu_id = 2073951497845825536;
UPDATE sys_menu SET request_path = '/marketing/exhibition/mine/**' WHERE menu_id = 2073952028043599872;
UPDATE sys_menu SET request_path = '/marketing/exhibition/plan/**' WHERE menu_id = 2073952232767578112;
UPDATE sys_menu SET request_path = '/marketing/exhibition/visit/**' WHERE menu_id = 2073952406051053568;
UPDATE sys_menu SET request_path = '/hr/recruit/get/**' WHERE menu_id = 1843176420223111168;
UPDATE sys_menu SET request_path = '/hr/resume/get/**' WHERE menu_id = 1843178762276327424;
UPDATE sys_menu SET request_path = '/hr/interview/get/**' WHERE menu_id = 1864486097384873984;
UPDATE sys_menu SET request_path = '/hr/talent/file/get/**' WHERE menu_id = 1895373324461531136;
UPDATE sys_menu SET request_path = '/hr/offer/letter/get/**' WHERE menu_id = 1895391653783920640;
UPDATE sys_menu SET request_path = '/hr/gradeStandard/detail/**' WHERE menu_id = 2069322793912741888;
UPDATE sys_menu SET request_path = '/hr/gradePostStandard/detail/**' WHERE menu_id = 2069323720342220800;
UPDATE sys_menu SET request_path = '/hr/gradeArchive/detail/**' WHERE menu_id = 2069323943714074624;
UPDATE sys_menu SET request_path = '/hr/gradeApplication/**' WHERE menu_id = 2074039716118265856;
UPDATE sys_menu SET request_path = '/hr/gradeEvaluation/**' WHERE menu_id = 2074040174920597504;
UPDATE sys_menu SET request_path = '/hr/gradeSetting/get/**' WHERE menu_id = 2074040311868817408;
UPDATE sys_menu SET request_path = '/user/post/hr/detail/**' WHERE menu_id = 2061349940927655936;
UPDATE sys_menu SET request_path = '/hr/gradeLevel/detail/**' WHERE menu_id = 2061350270994214912;
UPDATE sys_menu SET request_path = '/hr/postSeq/**' WHERE menu_id = 2061642690181251072;
UPDATE sys_menu SET request_path = '/hr/gradeChannel/**' WHERE menu_id = 2061642855457800192;
UPDATE sys_menu SET request_path = '/hr/notice/page' WHERE menu_id = 2092794962201399296;

-- 2) 校验：已配置 request_path 的一二三/菜单总数
SELECT COUNT(*) AS configured_cnt FROM sys_menu WHERE delete_flag=0 AND menu_type IN (0,1,3) AND request_path IS NOT NULL AND request_path<>'';
