package com.huake.erp.system.pure_db_script;

import com.baomidou.mybatisplus.core.toolkit.StringPool;
import lombok.extern.slf4j.Slf4j;
import org.assertj.core.util.Lists;
import org.springframework.util.CollectionUtils;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.List;
import java.util.Objects;

/**
 * 导出数据库脚本
 *
 * @author heyangyang
 * @since 2023-12-17
 */
@Slf4j
public class ExportSqlScriptTest {
    private static Connection con; // 声明Connection对象
    private static String USER = "jh_root";
    private final static String PASSWORD = "Jh!@#$%^";

    private final static List<String> PROCEDURE_DEFINER= Lists.newArrayList("DEFINER=`jh_prod`@`%`", "DEFINER=`jh_root`@`%`");

    private static String SCHEMA_NAME = "erp-prod";

    private static final List<String> IGNORE_TABLES = Lists.newArrayList();


    public static Connection getConnection() { // 建立返回值为Connection的方法
        try { // 加载数据库驱动类
            Class.forName("com.mysql.cj.jdbc.Driver");
            con = DriverManager.getConnection("jdbc:mysql://jiuhuo.mysql.polardb.rds.aliyuncs.com:3306/" + SCHEMA_NAME + "?useUnicode=true&characterEncoding=utf-8&serverTimezone=GMT%2B8&tinyInt1isBit=false", USER, PASSWORD);
//            System.out.println("数据库连接成功");
        } catch (Exception e) {
            e.printStackTrace();
        }
        return con;
    }

    public static void main(String[] args) throws SQLException, ClassNotFoundException, IOException {
        jdbc();
    }

    public static void jdbc() throws SQLException, IOException {
        getConnection();
        Statement statement = con.createStatement();
        // 获取所有的表以及表的注释
        String sql = "SELECT * FROM information_schema.tables WHERE table_schema = '" + SCHEMA_NAME + "' and table_type = 'BASE TABLE' order by table_name";
        ResultSet resultSet = statement.executeQuery(sql);
        List<String> tables = Lists.newArrayList();
        while (resultSet.next()) {
            String tableName = resultSet.getString("table_name");
            tables.add(tableName);
        }

        log.error("All tables {}", tables);

        // 遍历表获取表的创建语句
        for (String table : tables) {
            String tableName = table.toString();
            if (IGNORE_TABLES.contains(tableName)) {
                continue;
            }
            exportTable(tableName, statement);
//            exportTableAll(tableName, statement);
            exportTableInit(tableName, statement);
        }
        exportProcedures(statement);

//        6.释放连接
        resultSet.close();
        statement.close();
        con.close();
    }

    /**
     * 导出表的全部信息
     *
     * @param tableName 表名
     * @param statement Statement
     */
    private static void exportTableAll(String tableName, Statement statement) throws SQLException, IOException {
        // 组装初始化数据
        ResultSet resultSet1 = statement.executeQuery("select * from " + tableName);
        StringBuilder builder = null;
        String location = TableLocationEnum.getLocation(tableName);
        File file = new File(location + File.separator + tableName + ".sql");
        FileWriter fw = new FileWriter(file, Boolean.TRUE);
        while (resultSet1.next()) {
            if (Objects.isNull(builder)) {
                builder = new StringBuilder();
                builder.append("insert into ").append(tableName).append(" values");
            }

            builder.append(StringPool.NEWLINE).append(StringPool.LEFT_BRACKET);
            for (int i = 1; i <= resultSet1.getMetaData().getColumnCount(); i++) {
                builder.append(getFileValue(resultSet1, i)).append(StringPool.COMMA);
            }
            builder.deleteCharAt(builder.length() - 1);
            builder.append(StringPool.RIGHT_BRACKET).append(StringPool.COMMA);
        }


        if (Objects.nonNull(builder)) {
            builder.deleteCharAt(builder.length() - 1);
            builder.append(StringPool.SEMICOLON).append(StringPool.NEWLINE);
            fw.append(builder.toString());
        }

        fw.close();
    }


    /**
     * 初始化表需要初始化的表数据
     *
     * @param tableName 表名
     * @param statement Statement
     */
    private static void exportTableInit(String tableName, Statement statement) throws SQLException, IOException {
        // 初始化表数据
        List<String> sqlList = TableInitEnum.getEnum(tableName);
        if (CollectionUtils.isEmpty(sqlList)) {
            return;
        }
        // 组装初始化数据
        String selectContent = String.join(" union all ", sqlList);
        // System.out.println(selectContent);
        ResultSet resultSet1 = statement.executeQuery(selectContent);
        StringBuilder builder = null;
        String location = TableLocationEnum.getLocation(tableName);
        File file = new File(location + File.separator + tableName + ".sql");
        FileWriter fw = new FileWriter(file, Boolean.TRUE);
        while (resultSet1.next()) {
            if (Objects.isNull(builder)) {
                builder = new StringBuilder();
                builder.append("insert into ").append(tableName).append(" values");
            }

            builder.append(StringPool.NEWLINE).append(StringPool.LEFT_BRACKET);
            for (int i = 1; i <= resultSet1.getMetaData().getColumnCount(); i++) {
                builder.append(getFileValue(resultSet1, i)).append(StringPool.COMMA);
            }
            builder.deleteCharAt(builder.length() - 1);
            builder.append(StringPool.RIGHT_BRACKET).append(StringPool.COMMA);
        }


        if (Objects.nonNull(builder)) {
            builder.deleteCharAt(builder.length() - 1);
            builder.append(StringPool.SEMICOLON).append(StringPool.NEWLINE);
            fw.append(builder.toString());
        }

        fw.close();
    }

    private static void exportProcedures(Statement statement) throws IOException, SQLException {
        for (String procedureName : ProcedureEnum.TYPE_ENUM_VALUE_LIST) {
            String location = TableLocationEnum.getLocation(procedureName);
            File fileDir = new File(location);
            if (!fileDir.exists()) {
                fileDir.mkdirs();
            }
            File file = new File(location + File.separator + procedureName + ".sql");
            if (file.exists()) {
                file.delete();
                file.createNewFile();
            }


            ResultSet resultSet = statement.executeQuery("show create procedure " + procedureName);
            while (resultSet.next()) {
                StringBuilder procedureComment = new StringBuilder("delimiter $$").append(StringPool.NEWLINE);
                procedureComment.append(resultSet.getString("Create Procedure"));
                procedureComment.append(StringPool.DOLLAR).append(StringPool.DOLLAR).append(StringPool.NEWLINE);
                String commentString = procedureComment.toString();
                for (String string : PROCEDURE_DEFINER) {
                    commentString = commentString.replace(string, "");
                }
                FileWriter fw = new FileWriter(file, Boolean.TRUE);
                fw.write(commentString);
                fw.close();
            }
        }
    }

    /**
     * 初始化建表sql脚本
     *
     * @param tableName 表名
     * @param statement Statement
     * @throws SQLException
     * @throws IOException
     */
    private static void exportTable(String tableName, Statement statement) throws SQLException, IOException {
        String createTableScript = "show create table " + tableName;
        ResultSet resultCreateTableSet = statement.executeQuery(createTableScript);

        // 表创建的sql语句
        while (resultCreateTableSet.next()) {
            String tableComment = resultCreateTableSet.getString("Create Table");
            System.out.println("tableName：" + tableName + " 创建sql语句：");

            String location = TableLocationEnum.getLocation(tableName);
            File fileDir = new File(location);
            if (!fileDir.exists()) {
                fileDir.mkdirs();
            }
            File file = new File(location + File.separator + tableName + ".sql");
            if (file.exists()) {
                file.delete();
                file.createNewFile();
            }
            FileWriter fw = new FileWriter(file);
            tableComment += StringPool.SEMICOLON + StringPool.NEWLINE;
            fw.write(tableComment);
            fw.close();
        }
    }

    public static String getFileValue(ResultSet resultSet, int index) throws SQLException {
        String str = resultSet.getString(index);
        if (Objects.isNull(str)) {
            return str;
        }
        switch (resultSet.getMetaData().getColumnType(index)) {
//            case Types.CHAR, Types.VARCHAR, Types.LONGVARCHAR:
//                return String.join(str, StringPool.SINGLE_QUOTE, StringPool.SINGLE_QUOTE);
            case Types.SMALLINT, Types.INTEGER, Types.BIGINT, Types.FLOAT, Types.DOUBLE, Types.NUMERIC, Types.DECIMAL, Types.TINYINT:
                return resultSet.getLong(index) + "";
            case Types.BIT:
                return String.join(resultSet.getString(index), "b'", StringPool.SINGLE_QUOTE);
//            case Types.DATE, Types.TIME, Types.TIMESTAMP:
//                return "timestamp'" + str;
            default:
                if (str.contains(StringPool.SINGLE_QUOTE)) {
                    str = str.replace(StringPool.SINGLE_QUOTE, StringPool.SINGLE_QUOTE + StringPool.SINGLE_QUOTE);
                }
                return String.join(str, StringPool.SINGLE_QUOTE, StringPool.SINGLE_QUOTE);
        }
    }
}
