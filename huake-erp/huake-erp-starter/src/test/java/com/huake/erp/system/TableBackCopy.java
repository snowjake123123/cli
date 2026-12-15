package com.huake.erp.system;

import lombok.Getter;
import lombok.Setter;
import org.junit.Test;

import java.io.Serializable;
import java.util.Arrays;
import java.util.List;

/**
 * @author heyangyang
 * @since 2026-04-08
 */

@Getter
@Setter
public class TableBackCopy implements Serializable {

    @Test
    public void test() {
        List<String> tables = Arrays.asList("biz_inq_inquiry_person", "biz_inq_pur_inquiry_duty_relation", "biz_inq_pur_inquiry_product_quotation", "biz_inq_pur_inquiry_product_spu_recommend",
                "biz_inq_pur_inquiry_quotation_ladder", "biz_inq_pur_inquiry_quotation_package", "biz_inq_pur_inquiry_sheet", "biz_inq_quotation_history", "biz_inq_sale_inquiry", "biz_inq_sale_inquiry_pd_count",
                "biz_inq_sale_inquiry_product_quotation", "biz_inq_sale_inquiry_product_spu", "biz_inq_sale_inquiry_relation");

        System.out.println("--     备份数据开始**********************************************************");
        for (String table : tables) {
            System.out.println("CREATE TABLE " + table + "_bak LIKE " + table + ";");
            System.out.println("INSERT " + table + "_bak SELECT * FROM " + table + ";");
        }
        System.out.println("--     备份数据结束**********************************************************");

        System.out.println("--     还原备份数据开始**********************************************************");
        System.out.println("delete from sys_file_related where obj_type = 178 and obj_id in (SELECT spu.inquiry_product_id FROM biz_inq_sale_inquiry inquiry " +
                           "inner join biz_inq_sale_inquiry_product_spu spu on spu.sale_inquiry_id = inquiry.inquiry_id" +
                           "where inquiry.source = 2);");
        for (String table : tables) {
            System.out.println("delete from " + table + ";");
            System.out.println("INSERT " + table + " SELECT * FROM " + table + "_bak;");
        }
        System.out.println("--     还原备份数据结束**********************************************************");

        System.out.println("--     删除备份数据开始**********************************************************");
        for (String table : tables) {
            System.out.println("drop table " + table + "_bak;");
        }
        System.out.println("--     删除备份数据结束**********************************************************");

    }


    @Test
    public void test1() {
        List<String> tables = Arrays.asList("biz_sale_inquiry_sheet", "biz_sale_inquiry_receive_relate", "biz_sale_inquiry_product_pricing"
                , "biz_inquiry_result", "biz_sale_inquiry_product", "biz_pur_inquiry_sheet", "biz_pur_inquiry_sku_ladder_price", "biz_pur_inquiry_sku_ladder_price_history"
                , "biz_pur_inquiry_receive_relate", "biz_pur_inquiry_product_spu", "biz_pur_inquiry_product_sku");

        System.out.println("--     备份数据开始**********************************************************");
        for (String table : tables) {
            System.out.println("CREATE TABLE " + table + "_bak LIKE " + table + ";");
            System.out.println("INSERT " + table + "_bak SELECT * FROM " + table + ";");
        }
        System.out.println("--     备份数据结束**********************************************************");

//        System.out.println("--     还原备份数据开始**********************************************************");
//        System.out.println("delete from sys_file_related where obj_type = 178 and obj_id in (SELECT spu.inquiry_product_id FROM biz_inq_sale_inquiry inquiry " +
//                           "inner join biz_inq_sale_inquiry_product_spu spu on spu.sale_inquiry_id = inquiry.inquiry_id" +
//                           "where inquiry.source = 2);");
//        for (String table : tables) {
//            System.out.println("delete from " + table + ";");
//            System.out.println("INSERT " + table + " SELECT * FROM " + table + "_bak;");
//        }
//        System.out.println("--     还原备份数据结束**********************************************************");

        System.out.println("--     删除表数据开始**********************************************************");
        for (String table : tables) {
            System.out.println("drop table " + table + ";");
        }
        System.out.println("--     删除备份数据结束**********************************************************");

    }

}
