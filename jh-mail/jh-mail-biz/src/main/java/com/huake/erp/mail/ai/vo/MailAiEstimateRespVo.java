package com.huake.erp.mail.ai.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.IOException;

/**
 * 剩余积分与本次预计消耗（REQ-0007 R-26）
 *
 * @author ai
 * @since 2026-11-15
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MailAiEstimateRespVo {

    /**
     * 企业剩余可用积分
     */
    @ApiModelProperty("企业剩余可用积分")
    @JsonFormat(shape = JsonFormat.Shape.NUMBER)
    @JsonSerialize(using = NumberLongSerializer.class)
    private Long balance;

    /**
     * 本次预计消耗下限
     */
    @ApiModelProperty("本次预计消耗下限")
    @JsonFormat(shape = JsonFormat.Shape.NUMBER)
    @JsonSerialize(using = NumberLongSerializer.class)
    private Long min;

    /**
     * 本次预计消耗上限
     */
    @ApiModelProperty("本次预计消耗上限")
    @JsonFormat(shape = JsonFormat.Shape.NUMBER)
    @JsonSerialize(using = NumberLongSerializer.class)
    private Long max;

    /**
     * 覆盖全局 Long->String 序列化器，按 JSON 数字输出积分数值
     */
    public static class NumberLongSerializer extends JsonSerializer<Long> {

        @Override
        public void serialize(Long value, JsonGenerator gen, SerializerProvider serializers) throws IOException {
            if (value == null) {
                gen.writeNull();
            } else {
                gen.writeNumber(value);
            }
        }
    }
}
