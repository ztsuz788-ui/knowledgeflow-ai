package com.example.knowledgeflowai.mapper;

import com.example.knowledgeflowai.entity.User;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface UserMapper {

    @Select("""
            SELECT *
            FROM sys_user
            WHERE username = #{username}
            """)
    User findByUsername(String username);

    @Select("""
            SELECT *
            FROM sys_user
            WHERE id = #{id}
            """)
    User findById(Long id);

    @Insert("""
            INSERT INTO sys_user (
                username,
                password,
                nickname,
                email,
                status
            )
            VALUES (
                #{username},
                #{password},
                #{nickname},
                #{email},
                1
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(User user);
}