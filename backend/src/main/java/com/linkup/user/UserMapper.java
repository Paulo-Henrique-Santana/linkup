package com.linkup.user;

import org.mapstruct.Mapper;

@Mapper
interface UserMapper {

	CurrentUser toCurrentUser(AppUser user);

}
