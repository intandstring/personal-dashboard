package com.dashboard.modules.games;

import com.dashboard.core.error.BadRequestException;
import com.dashboard.core.error.NotFoundException;
import com.dashboard.core.lookup.LookupDto;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GameService {

    private final GameRepository repository;
    private final GamePlatformRepository platformRepository;
    private final GameStatusRepository statusRepository;

    public GameService(GameRepository repository,
                       GamePlatformRepository platformRepository,
                       GameStatusRepository statusRepository) {
        this.repository = repository;
        this.platformRepository = platformRepository;
        this.statusRepository = statusRepository;
    }

    @Transactional(readOnly = true)
    public List<GameDto> list(String status) {
        if (status != null) {
            requireKnownStatus(status);
        }
        List<Game> games = status == null
                ? repository.findAllByOrderByTitleAsc()
                : repository.findByStatusOrderByTitleAsc(status);
        return games.stream().map(GameDto::from).toList();
    }

    @Transactional(readOnly = true)
    public List<LookupDto> listPlatforms() {
        return platformRepository.findAllByOrderBySortOrderAsc().stream()
                .map(p -> new LookupDto(p.getCode(), p.getLabel(), p.getIcon(), p.isDefault()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<LookupDto> listStatuses() {
        return statusRepository.findAllByOrderBySortOrderAsc().stream()
                .map(s -> new LookupDto(s.getCode(), s.getLabel(), null, s.isDefault()))
                .toList();
    }

    private void requireKnownStatus(String status) {
        if (!statusRepository.existsById(status)) {
            throw new BadRequestException("Unknown game status '%s'".formatted(status));
        }
    }

    private void requireValidLookups(GameRequest request) {
        requireKnownStatus(request.status());
        if (request.platform() != null && !platformRepository.existsById(request.platform())) {
            throw new BadRequestException("Unknown game platform '%s'".formatted(request.platform()));
        }
    }

    @Transactional
    public GameDto create(GameRequest request) {
        requireValidLookups(request);
        Game game = new Game(
                request.title(), request.platform(), request.status(), request.rating(),
                request.hoursPlayed(), request.startedAt(), request.finishedAt(), request.notes());
        return GameDto.from(repository.save(game));
    }

    @Transactional
    public GameDto update(Long id, GameRequest request) {
        requireValidLookups(request);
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
