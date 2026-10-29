package dev.sondank.projectbackend.mapper;

import dev.sondank.projectbackend.dto.appuser.AppUserCreateRequest;
import dev.sondank.projectbackend.dto.appuser.AppUserResponse;
import dev.sondank.projectbackend.dto.appuser.MeDTO;
import dev.sondank.projectbackend.model.AppUser;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface AppUserMapper {
    AppUser toEntity(AppUserCreateRequest request);

    AppUserResponse toDto(AppUser appUser);

    MeDTO.MeResponse toMeResponse(AppUser appUser);
}
