package dev.leocamacho.topicpractice.handlers.commands.impl;

import dev.leocamacho.topicpractice.handlers.commands.CreateQuestionHandler;
import dev.leocamacho.topicpractice.jpa.entities.AnswerOptionEntity;
import dev.leocamacho.topicpractice.jpa.entities.QuestionEntity;
import dev.leocamacho.topicpractice.jpa.repositories.AnswerOptionRepository;
import dev.leocamacho.topicpractice.jpa.repositories.QuestionRepository;
import dev.leocamacho.topicpractice.jpa.repositories.TopicRepository;
import org.springframework.stereotype.Component;

// ARQUITECTURA: Implementación con un único método público
@Component
public class CreateQuestionHandlerImpl implements CreateQuestionHandler {

    private final QuestionRepository questionRepository;
    private final AnswerOptionRepository answerOptionRepository;
    private final TopicRepository topicRepository;

    public CreateQuestionHandlerImpl(QuestionRepository questionRepository,
                                     AnswerOptionRepository answerOptionRepository,
                                     TopicRepository topicRepository) {
        this.questionRepository = questionRepository;
        this.answerOptionRepository = answerOptionRepository;
        this.topicRepository = topicRepository;
    }

    @Override
    public Result handle(Command command) {
        var topic = topicRepository.findById(command.topicId());
        if (topic.isEmpty()) return new Result.TopicNotFound();

        long correctCount = command.options().stream()
                .filter(AnswerOptionInput::isCorrect)
                .count();
        if (correctCount != 1) return new Result.NoCorrectOption();

        var question = new QuestionEntity();
        question.setContent(command.content());
        question.setType(command.type());
        question.setTopic(topic.get());

        var savedQuestion = questionRepository.save(question);

        command.options().forEach(opt -> {
            var option = new AnswerOptionEntity();
            option.setContent(opt.content());
            option.setCorrect(opt.isCorrect());
            option.setQuestion(savedQuestion);
            answerOptionRepository.save(option);
        });

        return new Result.Success(savedQuestion);
    }
}
