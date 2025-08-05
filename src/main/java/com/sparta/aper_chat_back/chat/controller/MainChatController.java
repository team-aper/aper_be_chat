package com.sparta.aper_chat_back.chat.controller;

import com.sparta.aper_chat_back.chat.dto.ChatParticipatingResponseDto;
import com.sparta.aper_chat_back.chat.dto.CreateChatRequestDto;
import com.sparta.aper_chat_back.chat.dto.RejectChatRequestDto;
import com.sparta.aper_chat_back.chat.dto.SimplifiedChatParticipatingResponseDto;
import com.sparta.aper_chat_back.chat.enums.ChatMessageEnum;
import com.sparta.aper_chat_back.chat.service.MainChatService;
import com.sparta.aper_chat_back.chat.docs.MainChatControllerDocs;
import com.sparta.aper_chat_back.global.dto.ResponseDto;

import com.sparta.aper_chat_back.global.security.user.UserDetailsImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.List;

@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/chat")
@RequiredArgsConstructor
@Slf4j
public class MainChatController implements MainChatControllerDocs {

    private final MainChatService mainChatService;

    @Override
    @PostMapping // 채팅방 생성 API
    public Mono<ResponseDto<Void>> createChat(
            @RequestBody CreateChatRequestDto createChatRequestDto,
            @AuthenticationPrincipal UserDetailsImpl userDetails) {
        Long userId = userDetails.user().getUserId();
        Long tutorId = createChatRequestDto.tutorId();

        return mainChatService.createChat(userId, tutorId, createChatRequestDto.message());
        // 이미 채팅방 생성되어 있으면, 해당 채팅방에 참석 여부 확인; 없다면 새로운 채팅방 생성
    }

    @Override
    @GetMapping("/{chatRoomId}") // 채팅방 생성 요청 수락 시, 호출하는 API (시스템 메시지)
    public Mono<ResponseDto<Void>> acceptChatRequest(@PathVariable Long chatRoomId,
                                                     @AuthenticationPrincipal UserDetailsImpl userDetails) {
        return mainChatService.acceptChatRequest(chatRoomId, userDetails.user().getUserId());
    }

    @Override
    @GetMapping("/status/chatRoom") // 해당 유저가 해당 채팅방 채팅을 읽었는 지 확인하는 API
    public ResponseDto<List<ChatParticipatingResponseDto>> checkReadStatus(@AuthenticationPrincipal UserDetailsImpl userDetails) {
        return mainChatService.checkReadStatus(userDetails.user().getUserId());
    }

    @Override
    @DeleteMapping("/status") // 튜터가 채팅 요청을 거절할 때, 호출하는 API
    public Mono<ResponseDto<Void>> rejectChatRequest(
            @RequestBody RejectChatRequestDto rejectChatRequestDto,
            @AuthenticationPrincipal UserDetailsImpl userDetails) {
        return mainChatService.rejectChatRoomRequest(rejectChatRequestDto.chatRoomId(), userDetails.user().getUserId(), rejectChatRequestDto.message());
    }

    @Override
    @DeleteMapping("/wrap/{chatRoomId}") // 튜터가 이제 채팅방을 종료한다고 할 때, 호출하는 API
    public Mono<ResponseDto<Void>> terminateChat (
            @PathVariable Long chatRoomId ) {
        return mainChatService.terminateChat(chatRoomId);
    }

    @Override
    @GetMapping // 현재 유저가 참여 중인 간단한 채팅방 목록을 가져오는 API
    public ResponseDto<List<SimplifiedChatParticipatingResponseDto>> getSimplifiedParticipatingChats(
            @AuthenticationPrincipal UserDetailsImpl userDetails) {
        List<SimplifiedChatParticipatingResponseDto> response = mainChatService.getSimplifiedParticipatingChats(userDetails.user().getUserId());
        return ResponseDto.success(ChatMessageEnum.CHAT_ROOMS_FOUND.getMessage(), response);
    }

}