package com.Quora.quora.topic;


import com.Quora.quora.Util.SlugUtils;
import com.Quora.quora.question.Question;
import com.Quora.quora.user.User;
import com.Quora.quora.user.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service

public class TopicService {

    @Autowired
    private TopicRepository topicRepository;
    @Autowired
    private UserRepository userRepository;
    public Topic createTopic(TopicDto topicDto) {
        String displayName = topicDto.getName().trim().replaceAll("\\s+", " ");
        if (displayName.length() > 50) {
            throw new IllegalArgumentException("Topic name too long (max 50 characters)");
        }

        String slug = SlugUtils.toSlug(displayName);
        if (topicRepository.existsBySlug(slug)) {
            throw new RuntimeException("Topic already exists");
        }
        Topic topic = Topic.builder()
                .name(displayName)
                .slug(slug)
                .description(topicDto.getDescription())
                .build();
        return topicRepository.save(topic);
    }
    public List<Topic> batchCreateTopic(List<TopicDto> topicDto) {
        List<String> displayName = topicDto.stream().map(t-> t.getName().trim().replaceAll("\\s+", " ")).collect(Collectors.toList());
        boolean invalidLengthExists=displayName.stream().anyMatch(c->c.length()>50);
        if(invalidLengthExists){
            throw new IllegalArgumentException("length exceeds");
        }
        List<String> slugs=displayName.stream().map(SlugUtils::toSlug).toList();
        boolean exists=slugs.stream().anyMatch(s->topicRepository.existsBySlug(s));
        if (exists) {
            throw new RuntimeException("Topic already exists");
        }
        List<Topic> topics=new ArrayList<>();
        for(int i=0;i<topicDto.size();i++){
            TopicDto dto=topicDto.get(i);
            String slug=slugs.get(i);
            String disName=displayName.get(i);
            Topic topic = Topic.builder()
                    .name(disName)
                    .slug(slug)
                    .description(dto.getDescription())
                    .build();
            topics.add(topic);
        }
        return topicRepository.saveAll(topics);
    }
    public void followTopic(Long usrId , Long topicId){
        User user = userRepository.findById(usrId)
                .orElseThrow(() -> new RuntimeException("user not found"));

        Topic topic=topicRepository.findById(topicId)
                .orElseThrow(()->new RuntimeException("Topic not found"));

        if(user.getFollowedTopics().add(topic)){
            topic.setFollowerCount(topic.getFollowerCount()+1);
            userRepository.save(user);
            topicRepository.save(topic);
        }




    }

    public void batchFollowTopic(Long usrId,List<Long> topicIds){
        if(topicIds==null || topicIds.isEmpty()) throw new RuntimeException("Topics are not selected while registering");

        User user = userRepository.findById(usrId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        // 2. Fetch ALL requested topics in ONE query
        List<Topic> topicsToFollow = topicRepository.findAllById(topicIds);

        // 3. Iterate and link them
        // We use a separate list to track topics that need their count updated
        List<Topic> modifiedTopics = new ArrayList<>();

        for(Topic topic:topicsToFollow){
            boolean isNewFollow = user.getFollowedTopics().add(topic);
            if(isNewFollow){
                topic.setFollowerCount(topic.getFollowerCount()+1);
                modifiedTopics.add(topic);
            }

        }

        userRepository.save(user);
        topicRepository.saveAll(modifiedTopics);

    }

    public void unFollowTopic(Long usrId,Long topicId){
        User user = userRepository.findById(usrId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Topic topic = topicRepository.findById(topicId)
                .orElseThrow(() -> new RuntimeException("Topic not found"));

        // Set.remove() returns true if item was present
        if (user.getFollowedTopics().remove(topic)) {
            topic.setFollowerCount(Math.max(0, topic.getFollowerCount() - 1));

            userRepository.save(user);
            topicRepository.save(topic);
        }

    }
    public List<TopicDto> searchTopic(String query) {
        List<TopicSummary> results = topicRepository.searchTopicHybrid(query.trim());

        return results.stream().map(this::mapToDto).toList();
    }

    private TopicDto mapToDto(TopicSummary topic) {
        return TopicDto.builder().name(topic.getName()).id(topic.getId()).build();

    }

    public CredentialTopicDetails getTopicDetails(Long id, String topic) {
        if (id == null) {
            throw new IllegalArgumentException("Topic not provided");
        }
        Topic searchTopic = topicRepository.findTopicById(id);
        if (searchTopic == null) {
            throw new IllegalArgumentException("Topic " + topic + " not available");

        }
        List<Question> list = searchTopic.getQuestions().stream().limit(10).toList();
        return CredentialTopicDetails.builder()
                .id(searchTopic.getId())
                .name(searchTopic.getName())
                .followerCount(searchTopic.getFollowerCount())
                .description(searchTopic.getDescription())
                .questions(list)
                .build();


    }

}
