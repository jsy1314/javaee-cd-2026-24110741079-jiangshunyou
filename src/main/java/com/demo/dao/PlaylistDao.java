package com.demo.dao;

import com.demo.entity.Playlist;
import com.demo.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * 歌单 DAO
 */
public class PlaylistDao {

    private final PlaylistTagDao tagDao = new PlaylistTagDao();

    private static final String BASE_SELECT =
            "SELECT p.id, p.title, p.description, p.creator, p.tag_id, p.cover, p.create_time, "
          + "       t.name AS tag_name, t.color AS tag_color, "
          + "       (SELECT COUNT(*) FROM t_collect c WHERE c.playlist_id = p.id) AS collect_count "
          + "  FROM t_playlist p LEFT JOIN t_tag t ON p.tag_id = t.id ";

    /** 查询全部歌单（按创建时间倒序） */
    public List<Playlist> findAll() {
        return query(BASE_SELECT + " ORDER BY p.id DESC", null);
    }

    /** 按标签筛选歌单（主标签或多标签关联命中均可） */
    public List<Playlist> findByTag(int tagId) {
        return query(BASE_SELECT
                        + " WHERE p.tag_id = ? OR EXISTS ("
                        + "   SELECT 1 FROM t_playlist_tag pt WHERE pt.playlist_id = p.id AND pt.tag_id = ?"
                        + " ) ORDER BY p.id DESC",
                ps -> {
                    ps.setInt(1, tagId);
                    ps.setInt(2, tagId);
                });
    }

    /** 关键词检索（标题或简介），转义 % 与 _ 避免被当成通配符 */
    public List<Playlist> search(String keyword) {
        String like = "%" + escapeLike(keyword) + "%";
        return query(BASE_SELECT
                        + " WHERE p.title LIKE ? ESCAPE '\\' OR p.description LIKE ? ESCAPE '\\'"
                        + " ORDER BY p.id DESC",
                ps -> {
                    ps.setString(1, like);
                    ps.setString(2, like);
                });
    }

    /** 推荐歌单（首页占位实现：按收藏数 + 随机取前 N 条） */
    public List<Playlist> findRecommend(int limit) {
        String sql = BASE_SELECT
                + " WHERE p.id NOT IN (SELECT playlist_id FROM t_collect GROUP BY playlist_id HAVING COUNT(*) >= 999) "
                + " ORDER BY collect_count DESC, RAND() LIMIT ?";
        return query(sql, ps -> ps.setInt(1, limit));
    }

    /** 按主键查询 */
    public Playlist findById(int id) {
        List<Playlist> list = query(BASE_SELECT + " WHERE p.id = ?", ps -> ps.setInt(1, id));
        return list.isEmpty() ? null : list.get(0);
    }

    /** 新增歌单，返回新主键，失败返回 -1 */
    public int insert(Playlist p) {
        String sql = "INSERT INTO t_playlist (title, description, creator, tag_id, cover) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, p.getTitle());
            ps.setString(2, p.getDescription());
            ps.setString(3, p.getCreator());
            if (p.getTagId() > 0) {
                ps.setInt(4, p.getTagId());
            } else {
                ps.setNull(4, java.sql.Types.INTEGER);
            }
            ps.setString(5, p.getCover());
            if (ps.executeUpdate() > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        return rs.getInt(1);
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return -1;
    }

    /** 按创建者昵称查询其创建的歌单（我的歌单） */
    public List<Playlist> findByCreator(String creator) {
        return query(BASE_SELECT + " WHERE p.creator = ? ORDER BY p.id DESC",
                ps -> ps.setString(1, creator));
    }

    /** 更新歌单基本信息（不改 creator / create_time） */
    public boolean update(Playlist p) {
        String sql = "UPDATE t_playlist SET title = ?, description = ?, tag_id = ?, cover = ? WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, p.getTitle());
            ps.setString(2, p.getDescription());
            if (p.getTagId() > 0) {
                ps.setInt(3, p.getTagId());
            } else {
                ps.setNull(3, java.sql.Types.INTEGER);
            }
            ps.setString(4, p.getCover());
            ps.setInt(5, p.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    /** 删除歌单（t_collect / t_playlist_tag 由外键级联删除） */
    public boolean delete(int id) {
        String sql = "DELETE FROM t_playlist WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    /** 统计歌单总数 */
    public int countAll() {
        String sql = "SELECT COUNT(*) FROM t_playlist";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    // ---------------- 内部工具 ----------------

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }

    /** 参数绑定回调，避免为每个查询写重复的 try-catch */
    private interface Binder {
        void bind(PreparedStatement ps) throws SQLException;
    }

    private List<Playlist> query(String sql, Binder binder) {
        List<Playlist> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (binder != null) {
                binder.bind(ps);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
            // 批量填充每个歌单的全部标签（主标签 + 附加标签）
            tagDao.attachTags(list);
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    private Playlist map(ResultSet rs) throws SQLException {
        Playlist p = new Playlist();
        p.setId(rs.getInt("id"));
        p.setTitle(rs.getString("title"));
        p.setDescription(rs.getString("description"));
        p.setCreator(rs.getString("creator"));
        p.setTagId(rs.getInt("tag_id"));
        p.setTagName(rs.getString("tag_name"));
        p.setTagColor(rs.getString("tag_color"));
        p.setCover(rs.getString("cover"));
        p.setCreateTime(rs.getString("create_time"));
        p.setCollectCount(rs.getInt("collect_count"));
        return p;
    }
}
