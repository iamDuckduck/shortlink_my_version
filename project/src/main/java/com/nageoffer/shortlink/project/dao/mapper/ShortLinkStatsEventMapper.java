package com.nageoffer.shortlink.project.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.nageoffer.shortlink.project.dao.entity.ShortLinkStatsEventDO;
import com.nageoffer.shortlink.project.dto.biz.ShortLinkStatsEventInsertDTO;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;

/**
 * Short-link statistics event persistence.
 */
public interface ShortLinkStatsEventMapper extends BaseMapper<ShortLinkStatsEventDO> {

    /**
     * Inserts the durable idempotency marker for a statistics event.
     */
    @Insert("INSERT INTO t_stats_event (event_id, full_short_url, gid, status, retry_count, error_message, create_time, update_time, del_flag) " +
            "VALUES (#{param.eventId}, #{param.fullShortUrl}, #{param.gid}, #{param.status}, #{param.retryCount}, #{param.errorMessage}, NOW(), NOW(), 0)")
    int insertStatsEvent(@Param("param") ShortLinkStatsEventInsertDTO requestParam);
}
