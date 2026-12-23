package com.yangsh.note.mapper;

import com.yangsh.note.model.Category;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface CategoryMapper {

    int insert(Category category);

    Category findById(@Param("id") Long id);

    List<Category> findAll();

    List<Category> searchPage(@Param("keyword") String keyword,
                              @Param("offset") int offset,
                              @Param("limit") int limit);

    long countSearch(@Param("keyword") String keyword);

    long countByParentId(@Param("parentId") Long parentId);

    int updateSortOrder(@Param("id") Long id, @Param("sortOrder") int sortOrder);

    int updateColor(@Param("id") Long id, @Param("color") String color);

    int deleteById(@Param("id") Long id);
}
