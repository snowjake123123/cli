package com.huake.erp.common.ai.mail;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.bp.service.BpCarrierArchivesService;
import com.huake.erp.bp.service.BpDealingsArchivesService;
import com.huake.erp.bp.service.BpSupplierArchivesService;
import com.huake.erp.common.service.BusinessMailAddressTipService;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.vo.BusinessMailTipAddressResultVo;
import com.huake.erp.common.vo.BusinessTipArchiveRespVo;
import com.huake.erp.crm.service.CrmCustomerBaseService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysParamSettingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 邮件智能建议的依据与往来邮件（REQ-0007 R-16～R-21）。
 *
 * <p>候选档案沿用写信页悬浮卡的匹配与排序（{@link BusinessMailAddressTipService}），但悬浮卡不做数据权限，
 * 这里对每个候选按各档案模块自己的「详情权限校验」重新过滤（R-17）；公海客户另受「公海客户邮件跟进」参数控制。
 * 一个可看的档案都没有时退回本人邮箱（R-18）。</p>
 *
 * @author ai
 * @since 2026-11-16
 */
@Service
@RequiredArgsConstructor
public class MailAiContextService {

    private static final Set<Integer> LIMITS = Set.of(10, 30, 50, 100);
    /**
     * 往来封数只数到参考封数上限：调用方只拿它和所选参考封数取小，多数的部分用不上，却要多扫邮件
     */
    private static final int MAIL_COUNT_CAP = Collections.max(LIMITS);
    private static final int DEFAULT_LIMIT = 30;
    private static final Pattern ANGLE = Pattern.compile("<([^>]+)>");
    private static final Integer OPEN_POOL = 1;

    private final BusinessMailAddressTipService tipService;
    private final CrmCustomerBaseService customerService;
    private final BpSupplierArchivesService supplierService;
    private final BpCarrierArchivesService carrierService;
    private final BpDealingsArchivesService dealingsService;
    private final SysParamSettingService paramService;
    private final MailAiContextMapper mapper;

    /**
     * 取依据与往来邮件
     *
     * @param req 请求
     * @return 上下文
     */
    public MailAiContextRespVo context(MailAiContextReqVo req) {
        MailAiContextRespVo resp = new MailAiContextRespVo();
        SecurityUserInfo user = SecurityUtil.authenticatedOrgUser();
        String address = normalize(req.getAddress());
        if (user == null || address == null) {
            resp.setMode("none");
            resp.setOptions(List.of());
            resp.setMailCount(0);
            return resp;
        }
        List<Candidate> candidates = candidates(address, user.getOrgId());
        List<MailAiContextRespVo.Option> options = candidates.stream().map(c -> {
            MailAiContextRespVo.Option option = c.option();
            option.setMailCount(mapper.countUpTo(query(address, user, c), MAIL_COUNT_CAP));
            return option;
        }).toList();
        resp.setOptions(options);
        // 用户选的档案须在可看的候选里，否则用默认第一个
        Candidate chosen = candidates.stream()
                .filter(c -> c.type().code.equals(req.getArchiveType()) && Objects.equals(c.archive().getId(), req.getArchiveId()))
                .findFirst().orElse(candidates.isEmpty() ? null : candidates.get(0));
        MailAiContextMapper.MailQuery q = query(address, user, chosen);
        if (chosen == null) {
            resp.setMode("own");
            resp.setMailCount(mapper.countUpTo(q, MAIL_COUNT_CAP));
        } else {
            resp.setMode("archive");
            resp.setSelected(options.get(candidates.indexOf(chosen)));
            resp.setMailCount(resp.getSelected().getMailCount());
            resp.setProfile(chosen.profile());
        }
        int limit = req.getLimit() == null || req.getLimit() <= 0 ? 0
                : LIMITS.contains(req.getLimit()) ? req.getLimit() : DEFAULT_LIMIT;
        if (limit > 0) {
            q.setLimit(limit);
            List<Long> mailIds = new ArrayList<>(mapper.listMailIds(q));
            if (req.getReplyMailId() != null) {
                Long reply = mapper.resolveReplyMail(q, req.getReplyMailId());
                resp.setReplyMailId(reply);
                if (reply != null && !mailIds.contains(reply)) {
                    mailIds.add(reply);
                }
            }
            resp.setMailIds(mailIds);
            resp.setAttachments(mailIds.isEmpty() ? Map.of() : mapper.listAttachments(q, mailIds, FileObjTypeEnum.MAIL_ATTACHMENT.getObjType())
                    .stream().collect(Collectors.groupingBy(MailAiContextMapper.Attachment::getMailId,
                            Collectors.mapping(MailAiContextMapper.Attachment::getName, Collectors.toList()))));
        }
        return resp;
    }

    /**
     * 悬浮卡同款候选档案（顺序即默认优先级），过滤掉当前用户打不开详情、看不到邮件跟进的
     */
    private List<Candidate> candidates(String address, Long orgId) {
        List<BusinessMailTipAddressResultVo> tips = tipService.getMailTipAddress(Set.of(address));
        List<BusinessTipArchiveRespVo> archives = tips.stream().filter(t -> address.equalsIgnoreCase(t.getMail()))
                .findFirst().map(BusinessMailTipAddressResultVo::getArchiveList).filter(CollUtil::isNotEmpty).orElse(List.of());
        boolean poolMailFollow = archives.stream().anyMatch(a -> OPEN_POOL.equals(a.getCustomerPosition()))
                && Boolean.TRUE.equals(paramService.getBooleanValue(SysParamKeyEnum.IS_ENABLE_OPEN_CRM_MAIL_FOLLOW, orgId));
        List<Candidate> result = new ArrayList<>();
        for (BusinessTipArchiveRespVo archive : archives) {
            ArchiveType type = ArchiveType.of(archive.getType());
            if (orgId.equals(archive.getOrgId()) && type != null && canView(type, archive, poolMailFollow)) {
                result.add(new Candidate(type, archive));
            }
        }
        return result;
    }

    private boolean canView(ArchiveType type, BusinessTipArchiveRespVo archive, boolean poolMailFollow) {
        Long id = archive.getId();
        return switch (type) {
            case CUSTOMER -> customerService.detailPermissionCheck(id, null, null).isSuccess()
                    && (!OPEN_POOL.equals(archive.getCustomerPosition()) || poolMailFollow);
            case SUPPLIER -> supplierService.detailPermissionCheck(id, null, null).isSuccess();
            case CARRIER -> carrierService.detailPermissionCheck(id).isSuccess();
            case DEALINGS -> dealingsService.detailPermissionCheck(id).isSuccess();
        };
    }

    private static MailAiContextMapper.MailQuery query(String address, SecurityUserInfo user, Candidate c) {
        MailAiContextMapper.MailQuery q = new MailAiContextMapper.MailQuery();
        q.setAddress(address);
        q.setOrgId(user.getOrgId());
        q.setTenantId(user.getTenantId());
        q.setUserId(user.getUserId());
        if (c == null) {
            q.setScope("own");
        } else if (c.type() == ArchiveType.CUSTOMER) {
            q.setScope("customer");
            q.setArchiveId(c.archive().getId());
            q.setMergerBillType(BizSourceBillTypeEnum.CUSTOMER.getValue());
        } else {
            q.setScope("partner");
        }
        return q;
    }

    /**
     * 「名字 &lt;a@b.com&gt;」取尖括号内，去空格；不像邮箱地址返回空
     */
    static String normalize(String raw) {
        if (CharSequenceUtil.isBlank(raw)) {
            return null;
        }
        Matcher m = ANGLE.matcher(raw);
        String address = (m.find() ? m.group(1) : raw).trim();
        return address.indexOf('@') > 0 ? address : null;
    }

    /**
     * 悬浮卡档案类型（BusinessTipArchiveRespVo.type）
     */
    enum ArchiveType {
        /**
         * 供货商
         */
        SUPPLIER(0, "supplier", "供货商"),
        /**
         * 承运商
         */
        CARRIER(1, "carrier", "承运商"),
        /**
         * 服务商
         */
        DEALINGS(2, "dealings", "服务商"),
        /**
         * 客户
         */
        CUSTOMER(3, "customer", "客户");

        private final int tipType;
        private final String code;
        private final String label;

        ArchiveType(int tipType, String code, String label) {
            this.tipType = tipType;
            this.code = code;
            this.label = label;
        }

        static ArchiveType of(Integer tipType) {
            return tipType == null ? null : Arrays.stream(values()).filter(t -> t.tipType == tipType).findFirst().orElse(null);
        }
    }

    /**
     * 可用的候选档案
     *
     * @param type    类型
     * @param archive 悬浮卡档案
     */
    record Candidate(ArchiveType type, BusinessTipArchiveRespVo archive) {

        MailAiContextRespVo.Option option() {
            MailAiContextRespVo.Option o = new MailAiContextRespVo.Option();
            o.setType(type.code);
            o.setTypeName(type.label);
            o.setId(archive.getId());
            o.setName(archive.getName());
            return o;
        }

        String profile() {
            StringBuilder sb = new StringBuilder("档案：").append(type.label).append(" · ").append(archive.getName());
            if (CharSequenceUtil.isNotBlank(archive.getContactName())) {
                sb.append("\n联系人：").append(archive.getContactName());
            }
            if (CharSequenceUtil.isNotBlank(archive.getChargeUserName())) {
                sb.append("\n分管人：").append(archive.getChargeUserName());
            }
            return sb.toString();
        }
    }
}
