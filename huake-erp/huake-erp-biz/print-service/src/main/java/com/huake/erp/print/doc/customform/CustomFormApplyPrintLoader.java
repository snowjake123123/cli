package com.huake.erp.print.doc.customform;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.form.entity.SysCustomFormApply;
import com.huake.erp.form.service.SysCustomFormApplyService;
import com.huake.erp.form.vo.req.SysCustomFormApplyPageReqVo;
import com.huake.erp.form.vo.resp.SysCustomFormApplyPageRespVo;
import com.huake.erp.form.vo.resp.SysCustomFormApplyPrintRespVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.PrintErrorCode;
import com.huake.erp.model.system.enums.AttachmentTypeEnum;
import com.huake.erp.print.common.PrintAttachmentService;
import com.huake.erp.print.common.PrintEnglish;
import com.huake.erp.print.common.PrintText;
import com.huake.erp.print.doc.LoadedDoc;
import com.huake.erp.print.doc.PrintAttachment;
import com.huake.erp.print.doc.PrintLoader;
import com.huake.erp.print.doc.PrintOwner;
import com.huake.erp.print.doc.PrintRecordItem;
import com.huake.erp.print.doc.PrintRecordQuery;
import com.huake.erp.print.doc.PrintRequest;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 自定义表单申请单取数（2026-11-07）：直接用旧版打印的取数 getPrintData（严格按申请单绑定的表单历史版本输出字段，
 * 选择器换成名字、日期范围 / 多选等回退申请单数据），字段整理成「字段名 + 字段值」。印章：没开审批，或审批通过才给。
 *
 * @author kian
 * @since 2026-11-07
 */
@Component
public class CustomFormApplyPrintLoader implements PrintLoader<CustomFormApplyPrint> {

    private static final int TEAM_APPLY_TYPE = 2;

    @Resource
    private PrintEnglish english;
    @Resource
    private PrintAttachmentService attachmentService;
    @Resource
    private SysCustomFormApplyService sysCustomFormApplyService;

    @Override
    public Class<CustomFormApplyPrint> type() {
        return CustomFormApplyPrint.class;
    }

    @Override
    public Integer billType() {
        return BizSourceBillTypeEnum.CUSTOM_FORM_APPLY.getValue();
    }

    @Override
    public Long orgOf(Long id) {
        return Optional.ofNullable(sysCustomFormApplyService.getById(id)).map(SysCustomFormApply::getOrgId).orElse(null);
    }

    @Override
    public LoadedDoc<CustomFormApplyPrint> load(PrintRequest request) {
        Long id = request.id();
        SysCustomFormApply apply = sysCustomFormApplyService.getById(id);
        if (apply == null) {
            throw new ServiceException(PrintErrorCode.PRINT_DOC_NOT_FOUND);
        }
        SysCustomFormApplyPrintRespVo p = (SysCustomFormApplyPrintRespVo) sysCustomFormApplyService.getPrintData(id);
        if (p == null) {
            throw new ServiceException(PrintErrorCode.PRINT_DOC_NOT_FOUND);
        }
        List<CustomFormField> fields = CollUtil.emptyIfNull(p.getFieldList()).stream().map(f -> new CustomFormField(f.getFieldName(), f.getFieldValue())).toList();
        // 按字段名取值：同名字段只留第一个；名字里的「.」是路径分隔符，换成「·」
        Map<String, String> values = new LinkedHashMap<>();
        fields.stream().filter(f -> CharSequenceUtil.isNotBlank(f.name()))
                .forEach(f -> values.putIfAbsent(f.name().trim().replace('.', '·'), f.value()));
        CustomFormApplyPrint data = new CustomFormApplyPrint(p.getFormName(), p.getCode(), p.getApplyTime(),
                p.getPreparedName(), PrintText.en(p.getPreparedName(), request.uses("form.applicant") ? english.user(p.getPrintUserId()) : null),
                p.getDeptName(), PrintText.en(p.getDeptName(), request.uses("form.dept")
                        ? english.deptsByName(CharSequenceUtil.isBlank(p.getDeptName()) ? List.of() : List.of(p.getDeptName())).get(p.getDeptName()) : null),
                p.getBillStatusName(), p.getFlowStateName(), fields, values);
        List<PrintAttachment> attachments = attachmentService.of(
                sysCustomFormApplyService.getAttachment(id, AttachmentTypeEnum.DOCUMENT_ATTACHMENT),
                PrintAttachmentService.Group.DOC);
        return new LoadedDoc<>(data, new PrintOwner(p.getPrintOrgId(), p.getPrintUserId(), id, apply.getBillStatus(), apply.getFlowState(), null, null),
                attachments);
    }

    @Override
    public Page<PrintRecordItem> records(PrintRecordQuery query) {
        SysCustomFormApplyPageReqVo req = query.scoped(new SysCustomFormApplyPageReqVo());
        req.setApplyType(TEAM_APPLY_TYPE);
        req.setPageNum(query.page());
        req.setPageSize(query.size());
        Page<SysCustomFormApplyPageRespVo> page = sysCustomFormApplyService.page(req).getData();
        Page<PrintRecordItem> out = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        out.setRecords(page.getRecords().stream()
                .map(o -> new PrintRecordItem(String.valueOf(o.getId()), o.getCode(), o.getFormName(),
                        o.getBillDate() == null ? null : DateUtil.format(o.getBillDate(), "yyyy-MM-dd")))
                .toList());
        return out;
    }
}
