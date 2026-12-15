-- ==================================================================
-- 广告辅助资料分类重命名：广告资源类型 -> 广告类型
-- 适用库：已部署环境（sys_dict_data 为系统字典表，无 delete_flag 列）
-- 幂等：可重复执行
-- @author 苗朝府
-- @since 2026-09-04
-- ==================================================================

UPDATE sys_dict_data
SET dict_label = '广告类型',
    remark = '广告申请-资源明细-广告类型',
    update_time = NOW()
WHERE dict_type = 'sys_auxiliary_type'
  AND dict_value = 'AdResourceType'
  AND dict_label = '广告资源类型';

-- ==================================================================
-- 校验
-- ==================================================================
-- SELECT dict_code, dict_label, remark FROM sys_dict_data
-- WHERE dict_type = 'sys_auxiliary_type' AND dict_value = 'AdResourceType';
-- 应看到 dict_label = '广告类型'
-- ==================================================================
