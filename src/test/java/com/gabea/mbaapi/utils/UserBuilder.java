package com.gabea.mbaapi.utils;

import com.gabea.mbaapi.model.entities.UserProperties;
import com.gabea.mbaapi.model.enums.InstrumentEnum;
import com.gabea.mbaapi.model.enums.SituationEnum;
import com.gabea.mbaapi.model.enums.UserTypeEnum;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class UserBuilder {

    public static List<UserProperties> buildUserList() {

        List<UserProperties> userPropertiesList = new ArrayList<>();
        UserProperties userProperties = new UserProperties(1,"Bia", "bia@email.com", "123", InstrumentEnum.AGBE, UserTypeEnum.ROLE_USER, SituationEnum.UP_TO_DATE,
                true, false, Instant.now(), Instant.now());
        UserProperties userProperties2 = new UserProperties(2,"Gabe", "gabe@email.com", "12", InstrumentEnum.CAIXA, UserTypeEnum.ROLE_USER, SituationEnum.DEBIT,
                true, false, Instant.now(), Instant.now());
        UserProperties userProperties3 = new UserProperties(3,"Elisa", "elisa@email.com", "33", InstrumentEnum.AGBE, UserTypeEnum.ROLE_ADMIN, SituationEnum.UP_TO_DATE,
                true, false, Instant.now(), Instant.now());

        userPropertiesList.add(userProperties);
        userPropertiesList.add(userProperties2);
        userPropertiesList.add(userProperties3);
        return userPropertiesList;
    }
}
