-- 仅筛选 sys_file 自身异常的 OSS 文件，包含已删除和未删除记录；不代表源对象可恢复。
SELECT CAST(file_id AS CHAR) AS file_id,
       file_real_name, file_ext, file_storage_path, delete_flag
FROM sys_file
WHERE file_source_type = 'OSS'
  AND delete_flag IN (0, 1)
  AND REGEXP_LIKE(
      CONCAT_WS('', file_real_name, file_ext, file_storage_path) COLLATE utf8mb4_bin,
      '[[:cntrl:]\\x{FFFD}\\x{FFFE}\\x{FFFF}]'
  );
