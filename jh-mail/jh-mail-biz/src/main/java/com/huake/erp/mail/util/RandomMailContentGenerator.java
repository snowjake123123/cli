package com.huake.erp.mail.util;

import cn.hutool.core.util.RandomUtil;
import lombok.Data;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 随机邮件内容生成器
 *
 * @author xiaokang
 * @since 2025-08-14
 */
public class RandomMailContentGenerator {

    // 邮件类型（影响整体语气和结构）
    private enum MailType {
        INFORMATIVE,    // 信息通知型
        DISCUSSIVE,     // 讨论型
        URGENT,         // 紧急型
        APPRECIATIVE,   // 感谢型
        FOLLOWUP,       // 跟进型
        INVITATIONAL   // 邀请型
    }

    // 邮件主题模板 - 按类型分类
    private static final List<String> INFORMATIVE_SUBJECTS = Arrays.asList(
            "{}项目最新进展通报",
            "关于{}的实施说明",
            "{}系统更新公告",
            "{}政策变动通知",
            "{}数据统计结果"
    );

    private static final List<String> DISCUSSIVE_SUBJECTS = Arrays.asList(
            "关于{}方案的几点思考",
            "{}问题的解决方案探讨",
            "对{}计划的修改建议",
            "{}项目的优化方向讨论",
            "关于{}的不同观点交流"
    );

    private static final List<String> URGENT_SUBJECTS = Arrays.asList(
            "【紧急】{}事项亟待处理",
            "【重要】{}问题需立即关注",
            "【优先】请尽快处理{}",
            "【紧急通知】{}截止日期提前",
            "【重要提醒】{}存在风险"
    );

    private static final List<String> APPRECIATIVE_SUBJECTS = Arrays.asList(
            "感谢您对{}项目的支持",
            "祝贺{}团队取得优异成绩",
            "感谢您在{}工作中的贡献",
            "赞赏{}项目中的出色表现",
            "感谢您对{}问题的及时解决"
    );

    private static final List<String> FOLLOWUP_SUBJECTS = Arrays.asList(
            "关于{}事项的跟进询问",
            "{}项目后续安排确认",
            "跟进：{}问题的处理进度",
            "{}会议后续行动项跟进",
            "关于{}请求的再次提醒"
    );

    private static final List<String> INVITATIONAL_SUBJECTS = Arrays.asList(
            "诚邀参加{}会议",
            "邀请参与{}项目评审",
            "诚邀您加入{}工作小组",
            "邀请参加{}培训活动",
            "诚邀提供{}方面的专业意见"
    );

    // 业务领域扩展
    private static final List<String> BUSINESS_DOMAINS = Arrays.asList(
            "ERP系统升级", "客户关系管理", "财务数字化转型",
            "供应链优化", "人力资源数字化", "产品创新研发",
            "市场拓展策略", "销售业绩提升", "数据安全防护",
            "用户体验改进", "流程自动化", "跨境业务拓展",
            "品牌建设", "客户满意度提升", "成本控制优化"
    );

    // 详细状态描述
    private static final List<String> DETAILED_STATUSES = Arrays.asList(
            "系统测试已完成95%，发现3个 minor 级别的问题正在修复，预计本周五可完成最终版本发布",
            "客户反馈收集工作已结束，共收到有效反馈42条，其中功能改进建议28条，体验优化14条",
            "项目预算审核已通过，目前处于供应商筛选阶段，已有3家潜在合作伙伴进入评估名单",
            "第一阶段用户培训已完成，参训人员120人，考核通过率92%，针对未通过人员将安排补训",
            "数据迁移工作已完成60%，核心业务数据迁移准确率100%，剩余非核心数据预计下周完成"
    );

    // 问题描述
    private static final List<String> ISSUE_DESCRIPTIONS = Arrays.asList(
            "部分用户反映在高峰期系统响应延迟，最长可达3-5秒，影响工作效率",
            "新功能上线后发现与旧版本数据存在兼容性问题，约5%的历史数据无法正确显示",
            "供应商原材料供应出现延迟，可能导致生产计划推迟7-10天",
            "跨境支付流程遇到监管政策变化，需要重新设计合规方案",
            "核心团队成员因个人原因离职，关键岗位出现人才缺口"
    );

    // 解决方案
    private static final List<String> SOLUTIONS = Arrays.asList(
            "建议增加服务器节点，优化数据库查询语句，预计可将响应时间控制在1秒以内",
            "计划开发数据转换工具，批量处理历史数据，并增加数据校验机制防止类似问题",
            "正在联系备选供应商，同时与现有供应商协商赔偿方案，尽力减少对生产的影响",
            "已咨询法务部门和专业机构，计划在下周三前提交新的合规方案供审批",
            "启动紧急招聘流程，同时安排团队内部培训，确保关键工作不受影响"
    );

    // 会议/活动细节
    private static final List<String> MEETING_DETAILS = Arrays.asList(
            "时间：下周三下午2:00-4:00，地点：3楼会议室A，参会人员：项目组成员及各部门代表",
            "采用线上会议形式，会议链接将在会前1小时发送，预计时长90分钟，需提前准备相关数据",
            "活动将于本月底举行，地点待定，目前需要统计参与人数，请于本周五前反馈是否参加",
            "培训安排在下周，分为初级和高级两个场次，可根据自身情况选择合适的场次参加",
            "评审会定在周四上午，需要提前准备PPT演示材料，重点介绍项目亮点和面临的挑战"
    );

    // 感谢/赞赏内容
    private static final List<String> APPRECIATION_CONTENTS = Arrays.asList(
            "您提出的优化建议非常有价值，已经被采纳并纳入下一阶段的工作计划中",
            "在项目遇到困难时，您主动加班加点解决问题，确保了项目按时交付，这种敬业精神值得学习",
            "您的专业知识和丰富经验帮助团队避免了一个重大风险，为项目节省了大量时间和资源",
            "感谢您在跨部门协调中所做的努力，有效推动了各方达成共识，加速了项目进展",
            "您耐心指导新同事的态度让人印象深刻，为团队建设做出了积极贡献"
    );

    // 邮件正文模板 - 按类型设计不同风格
    private static final List<String> INFORMATIVE_TEMPLATES = Arrays.asList(
            "各位同事，\n\n大家好！现将{}的最新情况向大家做简要说明：\n\n当前状态：{}\n\n下一步计划：{}\n\n相关文档已上传至共享文件夹，如有需要可自行查阅。\n\n如有疑问，请随时与我联系。\n\n祝工作顺利！\n\n{}",

            "通知：\n\n关于{}，有几项重要信息需要同步给大家：\n\n1. {}\n2. {}\n3. {}\n\n以上事项将从{}开始执行，请大家提前做好准备。\n\n特此通知。\n\n{}"
    );

    private static final List<String> DISCUSSIVE_TEMPLATES = Arrays.asList(
            "您好，\n\n关于{}，我想和您交流一些想法。\n\n目前我们面临的情况是：{}\n\n我个人认为可以考虑{}的方案，理由是{}\n\n当然这只是初步想法，想听听您的意见和建议。如果方便，我们可以约个时间详细讨论一下。\n\n期待您的回复！\n\n{}",

            "各位团队成员，\n\n针对{}问题，我们收集到了几种不同的解决方案，各有优劣：\n\n方案一：{}，优势是{}，不足是{}\n方案二：{}，优势是{}，不足是{}\n\n请大家结合实际情况，发表自己的看法，我们将在周五前汇总讨论结果。\n\n谢谢！\n\n{}"
    );

    private static final List<String> URGENT_TEMPLATES = Arrays.asList(
            "【紧急通知】\n\n{}出现紧急情况：{}\n\n如不及时处理，可能会导致{}\n\n建议的紧急处理措施：{}\n\n请相关人员立即行动，并在{}前反馈处理进展。\n\n联系方式：{}\n\n{}",

            "各位相关负责人，\n\n紧急提醒：{}的截止日期已提前至{}，目前进度严重滞后！\n\n当前主要问题：{}\n\n需要协调的资源：{}\n\n请务必高度重视，采取一切必要措施确保按时完成。有任何困难请立即上报。\n\n{}"
    );

    private static final List<String> APPRECIATIVE_TEMPLATES = Arrays.asList(
            "尊敬的{}，\n\n衷心感谢您在{}中的辛勤付出和卓越贡献！\n\n{}\n\n您的努力为团队树立了良好榜样，也为项目的成功奠定了坚实基础。\n\n再次表示诚挚的感谢！期待未来继续携手合作！\n\n{}",

            "亲爱的团队，\n\n今天我想特别表扬{}在{}工作中的出色表现！\n\n{}\n\n这种{}的精神非常值得我们学习。希望大家继续保持这种良好的工作状态，共同创造更好的成绩！\n\n{}"
    );

    private static final List<String> FOLLOWUP_TEMPLATES = Arrays.asList(
            "您好，\n\n打扰了，想跟进一下关于{}的进展情况。\n\n之前我们约定{}，不知目前是否已经完成？\n\n如果遇到任何困难或需要协助，请随时告诉我。\n\n期待您的更新！\n\n{}",

            "关于{}事项，特此跟进：\n\n上次沟通结果：{}\n\n当前状态：{}\n\n下一步计划：{}\n\n请在{}前给予反馈，以便我们安排后续工作。\n\n谢谢！\n\n{}"
    );

    private static final List<String> INVITATIONAL_TEMPLATES = Arrays.asList(
            "尊敬的{}，\n\n诚邀您参加{}。\n\n活动详情：{}\n\n您在{}方面的专业知识和经验对我们非常重要，期待您的参与和指导。\n\n请于{}前告知是否能够参加，以便我们做好相关安排。\n\n感谢您的支持！\n\n{}",

            "您好，\n\n我们计划组织一次关于{}的讨论，希望能邀请您加入。\n\n讨论目的：{}\n\n时间安排：{}\n\n您的参与将对我们的工作提供很大帮助。如果您能参加，请回复确认，我们会发送更详细的资料。\n\n期待您的积极参与！\n\n{}"
    );

    // 发件人信息（增加职位和部门）
    private static final List<String> SENDERS = Arrays.asList(
            "张经理（技术部）", "李主管（市场部）", "王总监（产品中心）",
            "陈工程师（研发部）", "刘分析师（数据中心）", "赵专员（人力资源部）",
            "孙设计师（UI/UX团队）", "周经理（财务部）", "吴主任（行政部）",
            "郑总监（运营中心）", "钱工程师（测试部）", "冯经理（客户成功部）"
    );

    // 时间相关短语
    private static final List<String> TIME_PHRASES = Arrays.asList(
            "本周周五下班前", "下周三中午12点前", "本月底之前",
            "下周一开始", "三个工作日内", "下周一至周五"
    );

    // 优势描述
    private static final List<String> ADVANTAGES = Arrays.asList(
            "成本低，实施难度小", "效率高，能节省50%以上时间",
            "风险小，有成功案例可参考", "扩展性好，便于未来升级",
            "用户接受度高，学习成本低"
    );

    // 不足描述
    private static final List<String> DISADVANTAGES = Arrays.asList(
            "周期较长，需要3个月以上", "成本较高，超出预算20%",
            "技术难度大，需要外部专家支持", "与现有系统兼容性一般",
            "后期维护成本较高"
    );

    // 影响描述
    private static final List<String> IMPACT_DESCRIPTIONS = Arrays.asList(
            "项目延期至少两周，影响后续计划", "客户满意度下降，可能导致订单流失",
            "额外成本增加约10万元", "团队士气受到影响，工作效率降低",
            "合规风险增加，可能面临监管处罚"
    );

    // 行动目的
    private static final List<String> ACTION_PURPOSES = Arrays.asList(
            "解决当前面临的技术瓶颈", "优化用户体验，提高满意度",
            "降低运营成本，提高效率", "规避潜在风险，确保合规",
            "探索新的业务模式和增长点"
    );

    /**
     * 生成随机邮件内容（多样化版本）
     */
    public static MailContent generateRandomContent() {
        // 随机选择邮件类型
        MailType mailType = RandomUtil.randomEle(MailType.values());

        // 随机选择业务领域
        String domain = RandomUtil.randomEle(BUSINESS_DOMAINS);

        // 生成主题
        String subject = generateSubject(mailType, domain);

        // 生成发件人
        String sender = RandomUtil.randomEle(SENDERS);

        // 生成邮件内容
        String content = generateContent(mailType, domain, sender);

        // 生成时间戳（随机过去7天内的某个时间）
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime randomTime = now.minusDays(RandomUtil.randomInt(0, 7))
                .withHour(RandomUtil.randomInt(9, 18))
                .withMinute(RandomUtil.randomInt(0, 60));
        String timestamp = randomTime.format(DateTimeFormatter.ofPattern("yyyy年MM月dd日 HH:mm"));

        // 添加结尾信息
        content += "\n\n--\n";
        if (RandomUtil.randomBoolean()) {
            content += "本邮件包含重要业务信息，请妥善保管。";
        } else {
            content += "如需进一步沟通，请直接回复本邮件或致电联系。";
        }
        content += "\n发送时间：" + timestamp;

        return new MailContent(subject, content);
    }

    /**
     * 生成邮件主题
     */
    private static String generateSubject(MailType type, String domain) {
        String prefix = "";
        switch (type) {
            case INFORMATIVE:
                return prefix + RandomUtil.randomEle(INFORMATIVE_SUBJECTS).replace("{}", domain);
            case DISCUSSIVE:
                return prefix + RandomUtil.randomEle(DISCUSSIVE_SUBJECTS).replace("{}", domain);
            case URGENT:
                return prefix + RandomUtil.randomEle(URGENT_SUBJECTS).replace("{}", domain);
            case APPRECIATIVE:
                return prefix + RandomUtil.randomEle(APPRECIATIVE_SUBJECTS).replace("{}", domain);
            case FOLLOWUP:
                return prefix + RandomUtil.randomEle(FOLLOWUP_SUBJECTS).replace("{}", domain);
            case INVITATIONAL:
                return prefix + RandomUtil.randomEle(INVITATIONAL_SUBJECTS).replace("{}", domain);
            default:
                return prefix + "关于" + domain + "的邮件";
        }
    }

    /**
     * 根据邮件类型生成内容
     */
    private static String generateContent(MailType type, String domain, String sender) {
        switch (type) {
            case INFORMATIVE:
                return generateInformativeContent(domain, sender);
            case DISCUSSIVE:
                return generateDiscussiveContent(domain, sender);
            case URGENT:
                return generateUrgentContent(domain, sender);
            case APPRECIATIVE:
                return generateAppreciativeContent(domain, sender);
            case FOLLOWUP:
                return generateFollowupContent(domain, sender);
            case INVITATIONAL:
                return generateInvitationalContent(domain, sender);
            default:
                return "这是一封关于" + domain + "的邮件。\n\n" + sender;
        }
    }

    /**
     * 生成信息通知型邮件内容
     */
    private static String generateInformativeContent(String domain, String sender) {
        String template = RandomUtil.randomEle(INFORMATIVE_TEMPLATES);
        String status = RandomUtil.randomEle(DETAILED_STATUSES);
        String nextStep = RandomUtil.randomEle(SOLUTIONS);
        String timePhrase = RandomUtil.randomEle(TIME_PHRASES);

        if (template.contains("{}") && template.indexOf("{}") != template.lastIndexOf("{}")) {
            if (template.split("\\{\\}").length - 1 == 4) {
                return template.replaceFirst("\\{\\}", domain)
                        .replaceFirst("\\{\\}", status)
                        .replaceFirst("\\{\\}", nextStep)
                        .replaceFirst("\\{\\}", sender);
            } else {
                String item1 = RandomUtil.randomEle(DETAILED_STATUSES);
                String item2 = RandomUtil.randomEle(SOLUTIONS);
                String item3 = RandomUtil.randomEle(TIME_PHRASES);
                return template.replaceFirst("\\{\\}", domain)
                        .replaceFirst("\\{\\}", item1)
                        .replaceFirst("\\{\\}", item2)
                        .replaceFirst("\\{\\}", item3)
                        .replaceFirst("\\{\\}", timePhrase)
                        .replaceFirst("\\{\\}", sender);
            }
        }
        return template.replace("{}", domain) + sender;
    }

    /**
     * 生成讨论型邮件内容
     */
    private static String generateDiscussiveContent(String domain, String sender) {
        String template = RandomUtil.randomEle(DISCUSSIVE_TEMPLATES);
        String issue = RandomUtil.randomEle(ISSUE_DESCRIPTIONS);
        String solution = RandomUtil.randomEle(SOLUTIONS);
        String reason = RandomUtil.randomEle(ADVANTAGES);

        if (template.split("\\{\\}").length - 1 == 4) {
            return template.replaceFirst("\\{\\}", domain)
                    .replaceFirst("\\{\\}", issue)
                    .replaceFirst("\\{\\}", solution)
                    .replaceFirst("\\{\\}", reason)
                    .replaceFirst("\\{\\}", sender);
        } else {
            String sol1 = RandomUtil.randomEle(SOLUTIONS);
            String adv1 = RandomUtil.randomEle(ADVANTAGES);
            String dis1 = RandomUtil.randomEle(DISADVANTAGES);
            String sol2 = RandomUtil.randomEle(SOLUTIONS);
            String adv2 = RandomUtil.randomEle(ADVANTAGES);
            String dis2 = RandomUtil.randomEle(DISADVANTAGES);

            return template.replaceFirst("\\{\\}", domain)
                    .replaceFirst("\\{\\}", sol1)
                    .replaceFirst("\\{\\}", adv1)
                    .replaceFirst("\\{\\}", dis1)
                    .replaceFirst("\\{\\}", sol2)
                    .replaceFirst("\\{\\}", adv2)
                    .replaceFirst("\\{\\}", dis2)
                    .replaceFirst("\\{\\}", sender);
        }
    }

    /**
     * 生成紧急型邮件内容
     */
    private static String generateUrgentContent(String domain, String sender) {
        String template = RandomUtil.randomEle(URGENT_TEMPLATES);
        String issue = RandomUtil.randomEle(ISSUE_DESCRIPTIONS);
        String impact = RandomUtil.randomEle(IMPACT_DESCRIPTIONS);
        String solution = RandomUtil.randomEle(SOLUTIONS);
        String time = RandomUtil.randomEle(TIME_PHRASES);

        if (template.split("\\{\\}").length - 1 == 5) {
            return template.replaceFirst("\\{\\}", domain)
                    .replaceFirst("\\{\\}", issue)
                    .replaceFirst("\\{\\}", impact)
                    .replaceFirst("\\{\\}", solution)
                    .replaceFirst("\\{\\}", time)
                    .replaceFirst("\\{\\}", sender.split("（")[1].replace("）", ""))
                    .replaceFirst("\\{\\}", sender);
        } else {
            String deadline = RandomUtil.randomEle(TIME_PHRASES);
            String problem = RandomUtil.randomEle(ISSUE_DESCRIPTIONS);
            String resource = RandomUtil.randomEle(BUSINESS_DOMAINS);

            return template.replaceFirst("\\{\\}", domain)
                    .replaceFirst("\\{\\}", deadline)
                    .replaceFirst("\\{\\}", problem)
                    .replaceFirst("\\{\\}", resource)
                    .replaceFirst("\\{\\}", sender);
        }
    }

    /**
     * 生成感谢型邮件内容
     */
    private static String generateAppreciativeContent(String domain, String sender) {
        String template = RandomUtil.randomEle(APPRECIATIVE_TEMPLATES);
        String recipient = RandomUtil.randomEle(SENDERS);
        String appreciation = RandomUtil.randomEle(APPRECIATION_CONTENTS);

        if (template.split("\\{\\}").length - 1 == 4) {
            return template.replaceFirst("\\{\\}", recipient)
                    .replaceFirst("\\{\\}", domain)
                    .replaceFirst("\\{\\}", appreciation)
                    .replaceFirst("\\{\\}", sender);
        } else {
            String person = RandomUtil.randomEle(SENDERS);
            String behavior = RandomUtil.randomEle(new String[]{"敬业", "创新", "协作", "负责", "高效"});

            return template.replaceFirst("\\{\\}", person)
                    .replaceFirst("\\{\\}", domain)
                    .replaceFirst("\\{\\}", appreciation)
                    .replaceFirst("\\{\\}", behavior)
                    .replaceFirst("\\{\\}", sender);
        }
    }

    /**
     * 生成跟进型邮件内容
     */
    private static String generateFollowupContent(String domain, String sender) {
        String template = RandomUtil.randomEle(FOLLOWUP_TEMPLATES);
        String agreement = RandomUtil.randomEle(SOLUTIONS);
        String status = RandomUtil.randomEle(DETAILED_STATUSES);
        String nextStep = RandomUtil.randomEle(SOLUTIONS);
        String time = RandomUtil.randomEle(TIME_PHRASES);

        if (template.split("\\{\\}").length - 1 == 4) {
            return template.replaceFirst("\\{\\}", domain)
                    .replaceFirst("\\{\\}", agreement)
                    .replaceFirst("\\{\\}", status)
                    .replaceFirst("\\{\\}", sender);
        } else {
            String result = RandomUtil.randomEle(DETAILED_STATUSES);

            return template.replaceFirst("\\{\\}", domain)
                    .replaceFirst("\\{\\}", result)
                    .replaceFirst("\\{\\}", status)
                    .replaceFirst("\\{\\}", nextStep)
                    .replaceFirst("\\{\\}", time)
                    .replaceFirst("\\{\\}", sender);
        }
    }

    /**
     * 生成邀请型邮件内容
     */
    private static String generateInvitationalContent(String domain, String sender) {
        String template = RandomUtil.randomEle(INVITATIONAL_TEMPLATES);
        String recipient = RandomUtil.randomEle(SENDERS);
        String details = RandomUtil.randomEle(MEETING_DETAILS);
        String expertise = RandomUtil.randomEle(BUSINESS_DOMAINS);
        String time = RandomUtil.randomEle(TIME_PHRASES);

        if (template.split("\\{\\}").length - 1 == 5) {
            return template.replaceFirst("\\{\\}", recipient)
                    .replaceFirst("\\{\\}", domain)
                    .replaceFirst("\\{\\}", details)
                    .replaceFirst("\\{\\}", expertise)
                    .replaceFirst("\\{\\}", time)
                    .replaceFirst("\\{\\}", sender);
        } else {
            String purpose = RandomUtil.randomEle(ACTION_PURPOSES);
            String schedule = RandomUtil.randomEle(MEETING_DETAILS);

            return template.replaceFirst("\\{\\}", domain)
                    .replaceFirst("\\{\\}", purpose)
                    .replaceFirst("\\{\\}", schedule)
                    .replaceFirst("\\{\\}", sender);
        }
    }

    /**
     * 批量生成随机邮件
     */
    public static List<MailContent> generateMultiple(int count) {
        return Collections.singletonList(RandomUtil.randomInts(count)).stream()
                .map(i -> generateRandomContent())
                .collect(Collectors.toList());
    }

    public static void main(String[] args) {
        for (int i = 0; i < 10; i++) {
            System.out.println(RandomMailContentGenerator.generateRandomContent());
        }
    }

    @Data
    public static class MailContent {
        private String subject;
        private String content;

        public MailContent(String subject, String content) {
            this.subject = subject;
            this.content = content;
        }
    }
}