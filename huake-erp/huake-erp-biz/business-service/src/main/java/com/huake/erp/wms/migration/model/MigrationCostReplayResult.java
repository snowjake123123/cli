package com.huake.erp.wms.migration.model;

import com.huake.erp.wms.api.dto.migration.MigrationCostResultDto;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * ERP 成本回放结果及其输入摘要。
 */
@Getter
@Setter
public class MigrationCostReplayResult {

    private List<MigrationCostResultDto> records;

    private String costFactDigest;

    private String resultDigest;
}

