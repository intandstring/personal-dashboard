package com.dashboard.modules.games;

import com.dashboard.core.error.NotFoundException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GameService {

    private final GameRepository repository;

    public GameService(GameRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<GameDto> list(GameStatus status) {
        List<Game> games = status == null
                ? repository.findAllByOrderByTitleAsc()
                : repository.findByStatusOrderByTitleAsc(status);
        return games.stream().map(GameDto::from).toList();
    }

    @Transactional
    public GameDto create(GameRequest request) {
        Game game = new Game(
                request.title(), request.platform(), request.status(), request.rating(),
                request.hoursPlayed(), request.startedAt(), request.finishedAt(), request.notes());
        return GameDto.from(repository.save(game));
    }

    @Transactional
    public GameDto update(Long id, GameRequest request) {
        Game game = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Game %d not found".formatted(id)));
        game.update(
                request.title(), request.platform(), request.status(), request.rating(),
                request.hoursPlayed(), request.startedAt(), request.finishedAt(), request.notes());
        return GameDto.from(game);
    }

    @Transactional
    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new NotFoundException("Game %d not found".formatted(id));
        }
        repository.deleteById(id);
    }
}
