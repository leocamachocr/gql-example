package dev.leocamacho.topicpractice.handlers.queries.impl;

import dev.leocamacho.topicpractice.handlers.queries.GetQuestionsByTopicQuery;
import dev.leocamacho.topicpractice.jpa.repositories.QuestionRepository;
import dev.leocamacho.topicpractice.jpa.repositories.TopicRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

// GRAPHQL FEATURE: paginación cursor-based — cursor = Base64(offset numérico)
@Component
public class GetQuestionsByTopicQueryImpl implements GetQuestionsByTopicQuery {

    private final QuestionRepository questionRepository;
    private final TopicRepository topicRepository;

    public GetQuestionsByTopicQueryImpl(QuestionRepository questionRepository,
                                        TopicRepository topicRepository) {
        this.questionRepository = questionRepository;
        this.topicRepository = topicRepository;
    }

    @Override
    public Result query(Params params) {
        if (!topicRepository.existsById(params.topicId())) return new Result.TopicNotFound();

        int offset = decodeCursor(params.after());
        var pageable = PageRequest.of(offset / params.first(), params.first());
        var questions = questionRepository.findByTopicId(params.topicId(), pageable);

        long total = questionRepository.countByTopicId(params.topicId());
        boolean hasNextPage = (long) (offset + questions.size()) < total;

        String endCursor = questions.isEmpty()
                ? null
                : encodeCursor(offset + questions.size() - 1);

        return new Result.Success(questions, hasNextPage, endCursor);
    }

    private int decodeCursor(String cursor) {
        if (cursor == null) return 0;
        var decoded = new String(Base64.getDecoder().decode(cursor), StandardCharsets.UTF_8);
        return Integer.parseInt(decoded) + 1;
    }

    private String encodeCursor(int index) {
        return Base64.getEncoder().encodeToString(
                String.valueOf(index).getBytes(StandardCharsets.UTF_8));
    }
}
