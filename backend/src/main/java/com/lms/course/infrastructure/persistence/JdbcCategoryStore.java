package com.lms.course.infrastructure.persistence;

import com.lms.course.application.port.CategoryStore;
import com.lms.shared.kernel.ConflictException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
class JdbcCategoryStore implements CategoryStore {

    private final JdbcTemplate jdbc;

    JdbcCategoryStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Category> all() {
        return jdbc.query("select id, name from course.categories order by name",
                (row, n) -> new Category(row.getObject("id", UUID.class), row.getString("name")));
    }

    @Override
    public boolean exists(UUID id) {
        return jdbc.queryForObject("select count(*) from course.categories where id = ?",
                Integer.class, id) > 0;
    }

    @Override
    public void add(Category category) {
        try {
            jdbc.update("insert into course.categories (id, name) values (?, ?)",
                    category.id(), category.name());
        } catch (DuplicateKeyException duplicate) {
            throw new ConflictException("category_exists", "Danh mục đã tồn tại");
        }
    }

    @Override
    public void delete(UUID id) {
        jdbc.update("delete from course.categories where id = ?", id);
    }
}
