package com.iweb.mapper;

import com.iweb.entity.Student;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface StudentMapper {


    // 根据id查询
    @Select("select * from student where id=#{id}")
    Student queryStudentById(Integer id);

}
