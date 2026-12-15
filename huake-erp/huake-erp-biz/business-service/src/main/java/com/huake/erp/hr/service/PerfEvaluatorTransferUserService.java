package com.huake.erp.hr.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.hr.dao.PerfEvaluatorTransferUserMapper;
import com.huake.erp.hr.entity.PerfEvaluatorTransferUser;
import com.huake.erp.user.entity.SysUser;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 绩效评估转交人信息表 服务实现类
 *
 * @author heyangyang
 * @since 2025-03-08
 */
@Service
public class PerfEvaluatorTransferUserService extends ServiceImpl<PerfEvaluatorTransferUserMapper, PerfEvaluatorTransferUser> implements IService<PerfEvaluatorTransferUser> {

    /**
     * 获取用户信息
     *
     * @param evaluationId 评估id
     * @return 评分用户信息
     */
    public SysUser getCustomerNextNodeUser(Long evaluationId) {
        LambdaQueryWrapper<PerfEvaluatorTransferUser> queryWrapper = new LambdaQueryWrapper<PerfEvaluatorTransferUser>()
                .eq(PerfEvaluatorTransferUser::getEvaluationId, evaluationId)
                .orderByAsc(PerfEvaluatorTransferUser::getTransferUserId);

        List<PerfEvaluatorTransferUser> list = list(queryWrapper);
        if (CollUtil.isEmpty(list)) {
            return null;
        }

        PerfEvaluatorTransferUser perfEvaluatorTransferUser = list.get(0);
        SysUser user = new SysUser();
        user.setUserId(perfEvaluatorTransferUser.getUserId());
        user.setRealName(perfEvaluatorTransferUser.getUserName());

        // 删除当前节点信息
        removeById(perfEvaluatorTransferUser.getTransferUserId());
        return user;
    }
}
