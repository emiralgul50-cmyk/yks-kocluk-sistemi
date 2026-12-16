package com.ykskocluk.notice;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/bildirimler")
public class NoticeController {
    private final NoticeService notices;
    public NoticeController(NoticeService notices) {this.notices=notices;}
    @GetMapping NoticeService.Inbox list(){return notices.inbox();}
    @PostMapping("/{id}") void mark(@PathVariable long id){notices.mark(id);}
}
