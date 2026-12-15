package com.huake.erp.hr.typehandler;

import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;

import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;

/**
 * 考勤配置DATETIME与瞬时的上海时区转换，避免容器默认时区改变生效点。
 *
 * @author lwk
 * @since 2026-10-15
 */
public class HrAttLocalDateTimeTypeHandler extends BaseTypeHandler<Date> {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    @Override
    public void setNonNullParameter(PreparedStatement statement, int index, Date value, JdbcType type) throws SQLException {
        statement.setObject(index, LocalDateTime.ofInstant(value.toInstant(), ZONE));
    }

    @Override
    public Date getNullableResult(ResultSet result, String column) throws SQLException {
        return instant(result.getObject(column, LocalDateTime.class));
    }

    @Override
    public Date getNullableResult(ResultSet result, int column) throws SQLException {
        return instant(result.getObject(column, LocalDateTime.class));
    }

    @Override
    public Date getNullableResult(CallableStatement result, int column) throws SQLException {
        return instant(result.getObject(column, LocalDateTime.class));
    }

    private Date instant(LocalDateTime time) {
        return time == null ? null : Date.from(time.atZone(ZONE).toInstant());
    }
}
