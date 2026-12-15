-- 2026-11-16 展会名片识别改走 jh-ai（场景 marketing.card.ocr），不再读 platform_config 里的模型和 API Key。
-- 部署新版本、确认名片识别正常后执行（表里存的是直连模型的密钥，删掉后不再有明文 Key 留在业务库）。
-- 执行前可先备份：CREATE TABLE platform_config_bak_20261116 AS SELECT * FROM platform_config;
DROP TABLE IF EXISTS `platform_config`;
