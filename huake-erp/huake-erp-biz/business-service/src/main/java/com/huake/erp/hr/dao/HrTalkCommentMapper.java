package com.huake.erp.hr.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.HrTalkComment;
import org.apache.ibatis.annotations.Mapper;

/**
 * 面谈动态评论 Mapper（GGXM-2771 重构 R-04）
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Mapper
public interface HrTalkCommentMapper extends BaseMapper<HrTalkComment> {
}
