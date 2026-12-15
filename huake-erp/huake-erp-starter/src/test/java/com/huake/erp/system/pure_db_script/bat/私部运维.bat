chcp 65001
echo off
set DIR=D:\exportScript
set fileName=私部运维.sql
**::跳转到脚本所在的目录**
del %fileName%
CD. > %fileName%
type %DIR%\saas_script\*.sql >> %fileName%
echo "******************版本合并成功！**************************"
