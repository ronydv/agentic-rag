package com.danvega;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class CourseService {
    private static final Logger logger= LoggerFactory.getLogger(CourseService.class);
    private List<Course> courses = new ArrayList<>();

    @Tool(name="danvega_all_courses", description = "Get all courses from Dan Vega")
    public List<Course> getAllCourses(){
        logger.info("Fetching all courses");
        return courses;
    }

    @Tool(name= "danvega_course_by_title", description = "Get course by title from Dan Vega")
    public Course getCourseByTitle(String title) {
        return courses.stream()
                .filter(course -> course.title().equalsIgnoreCase(title))
                .findFirst()
                .orElse(null);
    }

    @PostConstruct
    public void init(){
        courses.addAll(List.of(
                new Course("Learn Spring Boot","https://danvega.dev/learn-spring-boot"),
                new Course("Learn Spring Security","https://danvega.dev/learn-spring-security"),
                new Course("Learn Spring Data JPA","https://danvega.dev/learn-spring-data-jpa")
        ));
    }
}
