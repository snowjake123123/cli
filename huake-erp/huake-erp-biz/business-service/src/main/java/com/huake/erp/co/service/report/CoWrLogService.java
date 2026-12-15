package com.huake.erp.co.service.report;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.co.dao.report.CoWrOperationLogMapper;
import com.huake.erp.co.entity.report.CoWrOperationLog;
import com.huake.erp.co.enums.report.LogObjectTypeEnum;
import com.huake.erp.co.vo.req.report.CoWrLogPageReqVo;
import com.huake.erp.co.vo.resp.report.CoWrFunnelItemVo;
import com.huake.erp.co.vo.resp.report.CoWrLogPageRespVo;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 工作报告中心-操作日志服务
 * <p>
 * 规则/模板/报告的全部写操作统一经此写入日志；日志只读不可删改。
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Slf4j
@Service
public class CoWrLogService extends ServiceImpl<CoWrOperationLogMapper, CoWrOperationLog> {

    /**
     * 操作日志分页查询
     *
     * @param reqVo 查询参数
     * @return 操作日志分页结果
     */
    public BaseResult<Page<CoWrLogPageRespVo>> page(CoWrLogPageReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        reqVo.setOrgId(simpleUser == null ? null : simpleUser.getOrgId());
        Page<CoWrLogPageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<CoWrLogPageRespVo> result = baseMapper.page(page, reqVo);
        if (CollUtil.isNotEmpty(result.getRecords())) {
            for (CoWrLogPageRespVo vo : result.getRecords()) {
                LogObjectTypeEnum type = LogObjectTypeEnum.of(vo.getObjectType());
                vo.setObjectTypeName(type == null ? null : type.getDesc());
            }
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 操作日志动态漏斗查询
     *
     * @param reqVo 查询参数
     * @return 漏斗选项分页结果
     */
    public BaseResult<Page<CoWrFunnelItemVo>> funnel(CoWrLogPageReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        reqVo.setOrgId(simpleUser == null ? null : simpleUser.getOrgId());
        Page<CoWrFunnelItemVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.funnel(page, reqVo));
    }

    /**
     * 记录操作日志
     *
     * @param objectType 对象类型 1规则 2模板 3报告
     * @param objectId   对象ID
     * @param objectName 对象名称
     * @param action     动作：新增/修改/启用/停用/删除/归档/解除归档
     * @param remark     备注
     */
    public void record(Integer objectType, Long objectId, String objectName, String action, String remark) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        CoWrOperationLog operationLog = new CoWrOperationLog();
        operationLog.setOrgId(simpleUser == null ? null : simpleUser.getOrgId());
        operationLog.setOperatorId(simpleUser == null ? null : simpleUser.getUserId());
        operationLog.setOperatorName(simpleUser == null ? null : simpleUser.getRealName());
        operationLog.setObjectType(objectType);
        operationLog.setObjectId(objectId);
        operationLog.setObjectName(objectName);
        operationLog.setAction(action);
        operationLog.setRemark(remark);
        save(operationLog);
    }
}
