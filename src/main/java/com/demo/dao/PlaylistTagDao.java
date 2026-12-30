package com.demo.dao;

import com.demo.entity.Playlist;
import com.demo.entity.Tag;
import com.demo.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 歌单-标签多对多关联 DAO，对应表 t_playlist_tag（扩展功能 E-02：多标签）。
 * t_playlist.tag_id 仍作为主标签保留；本表存放附加标签。
 * 一个歌单的「全部标签」= 主标签 + 附加标签，按标签 id 排序去重。
 */
public class PlaylistTagDao {

    /**
     * 批量为歌单列表填充 tags 字段（主标签 + 附加标签），一次查询避免 N+1。
     * 供 PlaylistDao / CollectDao 查询结果复用。
     */
    public void attachTags(List<Playlist> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        Map<Integer, List<Tag>> extraMap = loadExtraTags(list);
        for (Playlist p : list) {
            Set<Tag> merged = new LinkedHashSet<>();
            if (p.getTagId() > 0 && p.getTagName() != null) {
                merged.add(new Tag(p.getTagId(), p.getTagName(), p.getTagColor()));
            }
            List<Tag> extras = extraMap.get(p.getId());
            if (extras != null) {
                merged.addAll(extras);
            }
            List<Tag> tags = new ArrayList<>(merged);
            tags.sort(Comparator.comparingInt(Tag::getId));
            p.setTags(tags);
        }
    }

    /** 查询某歌单的全部标签（主标签 + 附加标签，按 id 排序去重） */
    public List<Tag> findTagsByPlaylist(int playlistId) {
        Playlist p = new Playlist();
        p.setId(playlistId);
        List<Playlist> one = new ArrayList<>();
        one.add(p);
        // 主标签信息未知时，直接从 t_playlist JOIN t_tag 补齐
        String mainSql = "SELECT tag_id FROM t_playlist WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(mainSql)) {
            ps.setInt(1, playlistId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    p.setTagId(rs.getInt("tag_id"));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        if (p.getTagId() > 0) {
            String tagSql = "SELECT id, name, color FROM t_tag WHERE id = ?";
            try (Connection conn = DBUtil.getConnection();
                 PreparedStatement ps = conn.prepareStatement(tagSql)) {
                ps.setInt(1, p.getTagId());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        p.setTagName(rs.getString("name"));
                        p.setTagColor(rs.getString("color"));
                    }
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
        attachTags(one);
        return p.getTags();
    }

    /**
     * 替换某歌单的附加标签（先删后插，单事务）。
     * @param tagIds 附加标签 id 列表（应已校验合法性，且不含主标签）
     * @return 成功返回 true
     */
    public boolean replaceTags(int playlistId, List<Integer> tagIds) {
        String del = "DELETE FROM t_playlist_tag WHERE playlist_id = ?";
        String ins = "INSERT IGNORE INTO t_playlist_tag (playlist_id, tag_id) VALUES (?, ?)";
        try (Connection conn = DBUtil.getConnection()) {
            boolean auto = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try (PreparedStatement psDel = conn.prepareStatement(del)) {
                psDel.setInt(1, playlistId);
                psDel.executeUpdate();
            }
            if (tagIds != null && !tagIds.isEmpty()) {
                try (PreparedStatement psIns = conn.prepareStatement(ins)) {
                    for (Integer tagId : tagIds) {
                        psIns.setInt(1, playlistId);
                        psIns.setInt(2, tagId);
                        psIns.addBatch();
                    }
                    psIns.executeBatch();
                }
            }
            conn.commit();
            conn.setAutoCommit(auto);
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    /** 删除某歌单的全部附加标签（删除歌单时可显式调用；外键级联也会处理） */
    public void deleteByPlaylist(int playlistId) {
        String sql = "DELETE FROM t_playlist_tag WHERE playlist_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, playlistId);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // ---------------- 内部工具 ----------------

    private Map<Integer, List<Tag>> loadExtraTags(List<Playlist> playlists) {
        Map<Integer, List<Tag>> map = new HashMap<>();
        StringBuilder in = new StringBuilder();
        for (int i = 0; i < playlists.size(); i++) {
            if (i > 0) in.append(',');
            in.append('?');
        }
        String sql = "SELECT pt.playlist_id, t.id, t.name, t.color "
                + "  FROM t_playlist_tag pt JOIN t_tag t ON pt.tag_id = t.id "
                + " WHERE pt.playlist_id IN (" + in + ") ORDER BY t.id";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < playlists.size(); i++) {
                ps.setInt(i + 1, playlists.get(i).getId());
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    map.computeIfAbsent(rs.getInt("playlist_id"), k -> new ArrayList<>())
                            .add(new Tag(rs.getInt("id"), rs.getString("name"), rs.getString("color")));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return map;
    }
}
