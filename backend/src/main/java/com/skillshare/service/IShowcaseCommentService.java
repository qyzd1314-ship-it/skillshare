package com.skillshare.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.skillshare.dto.Result;
import com.skillshare.entity.ShowcaseComment;

public interface IShowcaseCommentService extends IService<ShowcaseComment> {
    Result addComment(ShowcaseComment comment);
    Result queryByShowcaseId(Long showcaseId, Integer current);
}

