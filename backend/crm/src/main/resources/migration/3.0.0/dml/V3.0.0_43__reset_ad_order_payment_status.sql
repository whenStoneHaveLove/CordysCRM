-- ============================================================
-- 重置广告订单付款进度（DML）
-- 版本: 3.0.0.43
-- 背景:
--   旧流程从未回写 ad_order.media_payment_status（一直是默认值 0），
--   改造为「多付款单 + 部分支付」后，需按「累计已付 vs 实际应付(返点后)」
--   统一重算付款进度，使历史订单显示正确的 已支付/部分支付/未支付。
-- 口径（业务确认）:
--   - 累计已付 = ad_order.media_paid_amount（付款动作累加，售前已有维护）
--   - 实际应付 = ad_order.actual_media_payable_amount（返点后）
--   - paid <= 0            -> 0 待付
--   - paid >= actual       -> 20 已付（业务确认：有人按应付付、有人按实际应付付，
--                             即使付款金额 > 实际应付也按 >= 判已付）
--   - 0 < paid < actual    -> 10 部分付
-- 说明:
--   1) 仅刷 media_payment_status；payment_done 字段原有程序维护，本脚本不动。
--   2) 不改动任何金额字段（media_paid_amount / actual_media_payable_amount 等）。
--   3) 作废订单（status = 100）不参与重算，保持原值。
--   4) 幂等：重复执行结果相同。
-- ============================================================
SET SESSION innodb_lock_wait_timeout = 7200;

UPDATE `ad_order`
SET `media_payment_status` = CASE
        WHEN IFNULL(`media_paid_amount`, 0) <= 0 THEN 0
        WHEN IFNULL(`media_paid_amount`, 0) >= IFNULL(`actual_media_payable_amount`, 0) THEN 20
        ELSE 10 END
WHERE `deleted` = 0
  AND `status` != 100;

SET SESSION innodb_lock_wait_timeout = DEFAULT;
