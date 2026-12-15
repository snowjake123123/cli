package com.huake.erp.common.tools.util;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.base.vo.EnableOrDisableReqVoV2;

import java.util.Collection;
import java.util.Date;
import java.util.List;

/**
 * 自定义快速sql工具类
 *
 * @author Liuzy
 * @since 2023-02-22
 */
public final class QuickSqlUtil {

    private QuickSqlUtil() {
    }

    /**
     * 启用禁用
     *
     * @param <T>        the type parameter
     * @param reqVo      EnableOrDisableReqVo对象
     * @param baseMapper mapper
     * @param statusName 字段名称
     * @return BaseResult base result
     */
    public static <T> BaseResult<Integer> enableOrDisable(EnableOrDisableReqVo reqVo,
                                                          JhBaseMapper<T> baseMapper, String statusName) {
        BaseResult<Integer> result = checkInvalid(reqVo);
        return result.isSuccess() ? BaseResult.ofSuccess(baseMapper.enableOrDisable(reqVo.getIdList(),
                reqVo.getStatus(), statusName)) : result;
    }


    /**
     * 批量逻辑删除数据
     *
     * @param baseMapper  数据访问层接口
     * @param primaryKeys 主键集合
     * @param <T>         泛型参数
     * @return 删除成功数
     */
    public static <T> Integer logicBatchDelete(JhBaseMapper<T> baseMapper, Collection<Long> primaryKeys) {
        if (CollUtil.isEmpty(primaryKeys)) {
            return 0;
        }
        return baseMapper.logicBatchDelete(primaryKeys);
    }

    /**
     * 启用禁用
     *
     * @param <T>        the type parameter
     * @param reqVo      EnableOrDisableReqVo对象
     * @param baseMapper mapper
     * @return BaseResult base result
     */
    public static <T> BaseResult<Integer> enableOrDisable(EnableOrDisableReqVo reqVo, JhBaseMapper<T> baseMapper) {
        return enableOrDisable(reqVo, baseMapper, "is_enabled");
    }

    /**
     * 校验数据
     *
     * @param reqVo EnableOrDisableReqVo对象
     * @return 是否规范
     */
    private static BaseResult<Integer> checkInvalid(EnableOrDisableReqVo reqVo) {
        List<Long> idList = reqVo.getIdList();
        Integer status = reqVo.getStatus();
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(CommonErrorCode.OPERATE_IS_EMPTY_INVALID);
        }
        if (Boolean.FALSE.equals(EnableDisableEnum.checkValue(status))) {
            return BaseResult.ofFail(CommonErrorCode.ENABLE_DISABLE_INVALID);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 启用禁用V2.0
     * by wangkai 2023-03-03
     *
     * @param <T>           Entity泛型
     * @param reqVo         EnableOrDisableReqVo对象
     * @param baseMapper    mapper
     * @param statusColumn  启用禁用状态字段名，为null时默认`is_enabled`
     * @param primaryColumn idList的字段名，为null时默认`id`
     * @return BaseResult base result
     */
    public static <T> BaseResult<Integer> enableOrDisable(EnableOrDisableReqVoV2 reqVo,
                                                          BaseMapper<T> baseMapper,
                                                          String statusColumn,
                                                          String primaryColumn) {
        List<Long> idList = reqVo.getIdList();
        Boolean status = reqVo.getStatus();
        UpdateWrapper<T> wrapper = new UpdateWrapper<>();
        if (StringUtils.isNotEmpty(statusColumn)) {
            wrapper.set(statusColumn, status);
        } else {
            wrapper.set("is_enabled", status);
        }
        if (StringUtils.isNotEmpty(primaryColumn)) {
            wrapper.in(primaryColumn, idList);
        } else {
            wrapper.in("id", idList);
        }
        return BaseResult.ofSuccess(baseMapper.update(wrapper));
    }

    /**
     * 批量逻辑删除数据
     *
     * @param codeColumn    code 字段名
     * @param primaryColumn 主键字段名
     * @param primaryKeys   主键集合
     * @param userId        用户id
     * @param baseMapper    数据访问层接口
     * @param <T>           泛型参数
     * @return 删除成功数
     */
    public static <T> void deleteBatch(String codeColumn, String primaryColumn,
                                       List<Long> primaryKeys, Long userId,
                                       BaseMapper<T> baseMapper) {
        UpdateWrapper<T> updateWrapper = new UpdateWrapper<T>()
                .set(" delete_flag", NormalDeleteEnum.DELETED.getKey())
                .setSql(codeColumn + " = concat(" + codeColumn + ", '-', '" + System.currentTimeMillis() + "')")
                .set("update_time", new Date())
                .set("update_by", userId)
                .in(primaryColumn, primaryKeys);
        baseMapper.update(updateWrapper);
    }

    /**
     * 批量修改协作人信息
     *
     * @param <T>           泛型实体
     * @param baseMapper    数据访问层接口
     * @param idList        主键id集合
     * @param cooperationBy 协作人id
     * @param filedName     修改的主键
     * @return 是否成功
     */
    public static <T> BaseResult<Object> updateBatchCoordinator(BaseMapper<T> baseMapper,
                                                                List<Long> idList, Long cooperationBy, String filedName) {
        UpdateWrapper<T> wrapper = new UpdateWrapper<>();
        wrapper.set("cooperation_by", cooperationBy);
        wrapper.set("update_time", new Date());
        wrapper.set("update_by", SecurityUtil.getUser().getOriginalUser().getUserId());
        wrapper.in(filedName, idList);
        return BaseResult.ofSuccess(baseMapper.update(wrapper));
    }
}



