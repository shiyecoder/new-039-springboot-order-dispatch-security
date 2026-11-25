package com.daijia.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/** 统计看板聚合查询：全部为只读聚合 SQL */
@Mapper
public interface StatsMapper {

    /** 今日概览：订单数、在线司机、待派单、未处理安全事件 */
    @Select("SELECT " +
            "(SELECT COUNT(1) FROM drive_order WHERE deleted = 0 AND DATE(create_time) = CURDATE()) AS todayOrders, " +
            "(SELECT COUNT(1) FROM drive_order WHERE deleted = 0 AND DATE(create_time) = DATE_SUB(CURDATE(), INTERVAL 1 DAY)) AS yesterdayOrders, " +
            "(SELECT COUNT(1) FROM driver WHERE deleted = 0 AND online = 1) AS onlineDrivers, " +
            "(SELECT COUNT(1) FROM drive_order WHERE deleted = 0 AND status = 0) AS pendingOrders, " +
            "(SELECT COUNT(1) FROM safety_event WHERE status = 0) AS pendingEvents, " +
            "(SELECT COUNT(1) FROM drive_order WHERE deleted = 0 AND status = 3) AS finishedOrders, " +
            "(SELECT IFNULL(ROUND(AVG(rating), 2), 0) FROM order_review) AS avgRating, " +
            "(SELECT COUNT(1) FROM driver WHERE deleted = 0 AND background_check = 0) AS pendingAudit, " +
            "(SELECT COUNT(1) FROM driver WHERE deleted = 0 AND license_expire IS NOT NULL " +
            " AND license_expire BETWEEN CURDATE() AND DATE_ADD(CURDATE(), INTERVAL 30 DAY)) AS expiringDrivers")
    Map<String, Object> overview();

    /** 近 N 天订单量与安全事件数（趋势图） */
    @Select("SELECT DATE_FORMAT(d.day, '%m-%d') AS label, " +
            "IFNULL(o.cnt, 0) AS orders, IFNULL(e.cnt, 0) AS events FROM ( " +
            "  SELECT DATE_SUB(CURDATE(), INTERVAL seq DAY) AS day FROM ( " +
            "    SELECT 0 AS seq UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4 " +
            "    UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9 " +
            "    UNION ALL SELECT 10 UNION ALL SELECT 11 UNION ALL SELECT 12 UNION ALL SELECT 13) t " +
            ") d " +
            "LEFT JOIN (SELECT DATE(create_time) AS day, COUNT(1) AS cnt FROM drive_order WHERE deleted = 0 GROUP BY DATE(create_time)) o ON o.day = d.day " +
            "LEFT JOIN (SELECT DATE(create_time) AS day, COUNT(1) AS cnt FROM safety_event GROUP BY DATE(create_time)) e ON e.day = d.day " +
            "ORDER BY d.day")
    List<Map<String, Object>> trend();

    /** 夜间各时段订单量（近 7 天，20:00-02:59） */
    @Select("SELECT HOUR(create_time) AS hour, COUNT(1) AS cnt FROM drive_order " +
            "WHERE deleted = 0 AND create_time >= DATE_SUB(NOW(), INTERVAL 7 DAY) " +
            "GROUP BY HOUR(create_time) ORDER BY hour")
    List<Map<String, Object>> hourly();

    /** 订单状态分布 */
    @Select("SELECT status, COUNT(1) AS cnt FROM drive_order WHERE deleted = 0 GROUP BY status")
    List<Map<String, Object>> orderStatus();

    /** 安全事件类型分布 */
    @Select("SELECT type, COUNT(1) AS cnt FROM safety_event GROUP BY type")
    List<Map<String, Object>> eventType();

    /** 司机合规状态分布 */
    @Select("SELECT background_check AS bc, COUNT(1) AS cnt FROM driver WHERE deleted = 0 GROUP BY background_check")
    List<Map<String, Object>> driverCompliance();

    /** 订单量 Top N 司机 */
    @Select("SELECT d.id, d.name, d.rating, d.avatar, COUNT(o.id) AS orders, " +
            "IFNULL(SUM(o.amount), 0) AS amount FROM driver d " +
            "LEFT JOIN drive_order o ON o.driver_id = d.id AND o.status = 3 AND o.deleted = 0 " +
            "WHERE d.deleted = 0 GROUP BY d.id ORDER BY orders DESC, amount DESC LIMIT #{limit}")
    List<Map<String, Object>> topDrivers(@Param("limit") int limit);

    /** 某司机近 N 天收入（司机端收入页） */
    @Select("SELECT DATE_FORMAT(finish_time, '%m-%d') AS label, IFNULL(SUM(amount), 0) AS amount, COUNT(1) AS orders " +
            "FROM drive_order WHERE driver_id = #{driverId} AND status = 3 AND deleted = 0 " +
            "AND finish_time >= DATE_SUB(CURDATE(), INTERVAL #{days} DAY) " +
            "GROUP BY DATE_FORMAT(finish_time, '%m-%d') ORDER BY label")
    List<Map<String, Object>> dailyIncome(@Param("driverId") Long driverId, @Param("days") int days);

    /** 某司机累计数据 */
    @Select("SELECT COUNT(1) AS totalOrders, IFNULL(SUM(amount), 0) AS totalAmount, " +
            "IFNULL(SUM(CASE WHEN DATE_FORMAT(finish_time, '%Y-%m') = DATE_FORMAT(CURDATE(), '%Y-%m') THEN amount END), 0) AS monthAmount, " +
            "IFNULL(SUM(CASE WHEN DATE(finish_time) = CURDATE() THEN amount END), 0) AS todayAmount, " +
            "IFNULL(SUM(CASE WHEN DATE(finish_time) = CURDATE() THEN 1 END), 0) AS todayOrders " +
            "FROM drive_order WHERE driver_id = #{driverId} AND status = 3 AND deleted = 0")
    Map<String, Object> driverSummary(@Param("driverId") Long driverId);

    /** 安全事件处理时效（平均分钟） */
    @Select("SELECT IFNULL(ROUND(AVG(TIMESTAMPDIFF(MINUTE, create_time, handle_time)), 1), 0) AS avgMinutes " +
            "FROM safety_event WHERE status = 1 AND handle_time IS NOT NULL")
    Map<String, Object> eventHandleEfficiency();
}
