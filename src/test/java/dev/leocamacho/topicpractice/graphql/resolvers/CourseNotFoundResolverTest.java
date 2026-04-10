package dev.leocamacho.topicpractice.graphql.resolvers;

import dev.leocamacho.topicpractice.handlers.commands.CreateCourseHandler;
import dev.leocamacho.topicpractice.handlers.queries.GetCourseQuery;
import dev.leocamacho.topicpractice.handlers.queries.GetCoursesQuery;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.graphql.ExecutionGraphQlService;
import org.springframework.graphql.test.tester.ExecutionGraphQlServiceTester;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.UUID;

import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("test")
class CourseNotFoundResolverTest {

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
    private GetCourseQuery getCourseQuery;

    @MockitoBean
    private CreateCourseHandler createCourseHandler;

    @Test
    void getCourse_con_uuid_invalido_retorna_extension_COURSE_NOT_FOUND() {
        var invalidId = UUID.randomUUID();
        when(getCourseQuery.query(invalidId)).thenReturn(new GetCourseQuery.Result.NotFound());

        graphQlTester.document("""
                query GetCourse($id: ID!) {
                    getCourse(id: $id) {
                        name
                    }
                }
                """)
                .variable("id", invalidId.toString())
                .execute()
                .errors()
                .satisfy(errors -> {
                    var ext = errors.get(0).getExtensions();
                    assert ext != null;
                    assert "COURSE_NOT_FOUND".equals(ext.get("code"));
                    assert Integer.valueOf(404).equals(ext.get("httpStatus"));
                });
    }
}
