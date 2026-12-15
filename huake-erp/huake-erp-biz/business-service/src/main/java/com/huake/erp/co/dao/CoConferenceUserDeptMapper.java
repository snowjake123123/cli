package com.huake.erp.co.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.co.entity.CoConferenceUserDept;
import com.huake.erp.co.vo.common.UserDeptExt;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-03-30
 */
@Mapper
public interface CoConferenceUserDeptMapper extends BaseMapper<CoConferenceUserDept> {

    /**
     * 根据会议id获取参会部门及参会人员
     *
     * @param id      会议id
     * @param compere 是否是主持人
     * @return 参会人员及部门
     */
    List<UserDeptExt> listDeptAndUserByConferenceId(@Param("id") Long id, @Param("compere") Boolean compere);

    /**
     * 根据会议id获取参会人员id集合
     *
     * @param id 会议id
     * @return 参会人员id集合
     */
    Set<Long> listUserIdsByConferenceId(@Param("id") Long id);
}
