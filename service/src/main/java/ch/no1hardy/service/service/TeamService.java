package ch.no1hardy.service.service;

import ch.no1hardy.service.shared.error.MissingRequestBodyException;
import ch.no1hardy.service.shared.error.MissingRequestPropertyException;
import ch.no1hardy.service.front.team.TeamReq;
import ch.no1hardy.service.front.team.TeamRes;
import ch.no1hardy.service.mapper.TeamMapperImpl;
import ch.no1hardy.service.model.team.Team;
import ch.no1hardy.service.model.team.TeamRepository;
import ch.no1hardy.service.storage.StorageService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@AllArgsConstructor
public class TeamService {
    private final TeamRepository repository;
    private final TeamMapperImpl mapper;
    private final StorageService storageService;

    public List<TeamRes> list() {
        return repository.findAll().stream()
                .filter(Team::isActive)
                .sorted(Comparator.comparing(Team::getName))
                .map(mapper::toDto)
                .toList();
    }

    /**
     * Includes deleted Teams, because Games keep referring to them. Unknown ids are left out.
     */
    public Map<String, TeamRes> getTeamsById(Collection<String> ids) {
        return repository.findAllById(ids).stream().collect(Collectors.toMap(Team::getId, mapper::toDto));
    }

    public TeamRes create(TeamReq dto) {
        if (dto == null) throw new MissingRequestBodyException();

        if (dto.name() == null) throw new MissingRequestPropertyException("name", "string");
        if (dto.flag() == null) throw new MissingRequestPropertyException("flag", "string");
        if (dto.shortName() == null) throw new MissingRequestPropertyException("shortName", "string");

        Team team = repository.save(mapper.toEntity(dto));
        return mapper.toDto(team);
    }

    public String uploadFlag(MultipartFile flag) {
        return storageService.storeFlag(flag);
    }
}
