package com.huake.erp.mail.api.dto;

import lombok.Builder;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

@Data
@Builder
public class ListMailMergerDto implements Serializable {
    private List<MailMergerDto> mergeMails;
}

