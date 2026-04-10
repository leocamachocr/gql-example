package dev.leocamacho.topicpractice.graphql.resolvers;

import dev.leocamacho.topicpractice.handlers.queries.GetCoursesQuery;
import dev.leocamacho.topicpractice.jpa.entities.CourseEntity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.graphql.ExecutionGraphQlService;
import org.springframework.graphql.test.tester.ExecutionGraphQlServiceTester;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("test")
class GetCoursesResolverTest {

    @Autowired
    private ExecutionGraphQlService graphQlService;

    private GraphQlTester graphQlTester;

    @BeforeEach
    void setup() {
        graphQlTester = ExecutionGraphQlServiceTester.create(graphQlService);
    }

    @MockitoBean
    private GetCoursesQuery getCoursesQuery;

    @MockitoBean
    private dev.leocamacho.topicpractice.handlers.queries.GetCourseQuery getCourseQuery;

    @MockitoBean
    private dev.leocamacho.topicpractice.handlers.commands.CreateCourseHandler createCourseHandler;

    @Test
    void getCourses_retorna_lista_con_name_y_description() {
        var course1 = new CourseEntity();
        course1.setId(UUID.randomUUID());
        course1.setName("AWS Cloud Practitioner");
        course1.setDescription("Fundamentos AWS");

        var course2 = new CourseEntity();
        course2.setId(UUID.randomUUID());
        course2.setName("Spring Boot Avanzado");
        course2.setDescription("Patrones avanzados");

        when(getCoursesQuery.query()).thenReturn(new GetCoursesQuery.Result.Success(List.of(course1, course2)));

        graphQlTester.document("""
                query {
                    getCourses {
                        name
                        description
                    }
                }
                """)
                .execute()
                .path("getCourses[0].name").entity(String.class).isEqualTo("AWS Cloud Practitioner")
                .path("getCourses[0].description").entity(String.class).isEqualTo("Fundamentos AWS")
                .path("getCourses[1].name").entity(String.class).isEqualTo("Spring Boot Avanzado");
    }
}
