package caugarde.vote.model.dto.board;

import caugarde.vote.model.entity.Board;
import caugarde.vote.model.enums.BoardStatus;
import caugarde.vote.model.enums.BoardCategory;
import lombok.Getter;

import java.time.LocalDateTime;

public class BoardInfo {

    @Getter
    public static class Response {
        private Long id;
        private String title;
        private String content;
        private BoardStatus status;
        private Integer limitPeople;
        private LocalDateTime startDate;
        private LocalDateTime endDate;
        private BoardCategory category;

        public Response(Long id, String title, String content, Integer limitPeople,
                        LocalDateTime startDate, LocalDateTime endDate, BoardCategory category) {
            this.id = id;
            this.title = title;
            this.content = content;
            LocalDateTime now = LocalDateTime.now();
            this.status = !now.isBefore(endDate) ? BoardStatus.INACTIVE
                    : now.isBefore(startDate) ? BoardStatus.PENDING : BoardStatus.ACTIVE;
            this.limitPeople = limitPeople;
            this.startDate = startDate;
            this.endDate = endDate;
            this.category = category;
        }

        public static Response from(Board board) {
            return new Response(board.getId(), board.getTitle(), board.getContent(),
                    board.getLimitPeople(), board.getStartDate(), board.getEndDate(), board.getCategory());
        }
    }

}
