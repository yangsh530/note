package com.yangsh.note.mapper;

import com.yangsh.note.model.Note;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface NoteMapper {

    int insert(Note note);

    int update(Note note);

    Note findById(@Param("id") Long id);

    List<Note> search(@Param("keyword") String keyword, @Param("categoryId") Long categoryId);

    List<Note> searchPage(@Param("keyword") String keyword,
                          @Param("categoryId") Long categoryId,
                          @Param("offset") int offset,
                          @Param("limit") int limit);

    long countSearch(@Param("keyword") String keyword, @Param("categoryId") Long categoryId);

    int deleteById(@Param("id") Long id);

    long countByCategoryId(@Param("categoryId") Long categoryId);
}
