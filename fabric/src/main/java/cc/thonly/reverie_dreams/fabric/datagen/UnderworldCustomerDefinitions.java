package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.data.CustomerBudget;
import cc.thonly.reverie_dreams.data.CustomerEvaluation;
import cc.thonly.reverie_dreams.registry.content.BeverageProperties;
import cc.thonly.reverie_dreams.registry.content.CustomerEvaluationConsts;
import cc.thonly.reverie_dreams.registry.content.CustomerOrderConsts;
import cc.thonly.reverie_dreams.registry.content.FoodProperties;
import cc.thonly.reverie_dreams.registry.content.NPCRoleTypes;
import cc.thonly.reverie_dreams.registry.content.RoleChatConsts;
import cc.thonly.reverie_dreams.registry.content.RoleDescriptionConsts;
import java.util.List;
import cc.thonly.reverie_dreams.fabric.datagen.generator.AbstractCustomerProvider;

public final class UnderworldCustomerDefinitions {
    private UnderworldCustomerDefinitions() {}

    public static void register(AbstractCustomerProvider provider) {
        provider.addRare(NPCRoleTypes.KURODANI_YAMAME,
                new CustomerBudget(250, 400),
                List.of(
                        FoodProperties.UMAMI,
                        FoodProperties.SWEET,
                        FoodProperties.RAW,
                        FoodProperties.PHOTOGENIC,
                        FoodProperties.BIZARRE
                ),
                List.of(
                        FoodProperties.GREASY,
                        FoodProperties.SALTY,
                        FoodProperties.FIERY
                ),
                List.of(
                        BeverageProperties.LOW_ALCOHOL,
                        BeverageProperties.MID_ALCOHOL,
                        BeverageProperties.BEER,
                        BeverageProperties.SWEET
                ),
                List.of(
                        RoleChatConsts.ROLE_KURODANI_YAMAME_CHAT_0,
                        RoleChatConsts.ROLE_KURODANI_YAMAME_CHAT_1,
                        RoleChatConsts.ROLE_KURODANI_YAMAME_CHAT_2,
                        RoleChatConsts.ROLE_KURODANI_YAMAME_CHAT_3
                ),
                List.of(
                        CustomerOrderConsts.CUSTOMER_ORDER_KURODANI_YAMAME_0,
                        CustomerOrderConsts.CUSTOMER_ORDER_KURODANI_YAMAME_1,
                        CustomerOrderConsts.CUSTOMER_ORDER_KURODANI_YAMAME_2,
                        CustomerOrderConsts.CUSTOMER_ORDER_KURODANI_YAMAME_3,
                        CustomerOrderConsts.CUSTOMER_ORDER_KURODANI_YAMAME_4
                ),
                List.of(
                        RoleDescriptionConsts.ROLE_KURODANI_YAMAME_DESCRIPTION_0,
                        RoleDescriptionConsts.ROLE_KURODANI_YAMAME_DESCRIPTION_1,
                        RoleDescriptionConsts.ROLE_KURODANI_YAMAME_DESCRIPTION_2
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_KURODANI_YAMAME_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_KURODANI_YAMAME_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_KURODANI_YAMAME_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_KURODANI_YAMAME_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_KURODANI_YAMAME_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_KURODANI_YAMAME_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_KURODANI_YAMAME_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_KURODANI_YAMAME_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_KURODANI_YAMAME_EVALUATION_SEENREPELL
                )
        );

        provider.addRare(NPCRoleTypes.MIZUHASHI_PARSEE,
                new CustomerBudget(300, 400),
                List.of(
                        FoodProperties.SALTY,
                        FoodProperties.UMAMI,
                        FoodProperties.FRUITY,
                        FoodProperties.SPICY,
                        FoodProperties.SOUR
                ),
                List.of(
                        FoodProperties.SWEET
                ),
                List.of(
                        BeverageProperties.ALCOHOL_FREE,
                        BeverageProperties.CAN_HEATED,
                        BeverageProperties.DIRECT_DRINKING,
                        BeverageProperties.PUNGENT,
                        BeverageProperties.BITTER
                ),
                List.of(
                        RoleChatConsts.ROLE_MIZUHASHI_PARSEE_CHAT_0,
                        RoleChatConsts.ROLE_MIZUHASHI_PARSEE_CHAT_1,
                        RoleChatConsts.ROLE_MIZUHASHI_PARSEE_CHAT_2,
                        RoleChatConsts.ROLE_MIZUHASHI_PARSEE_CHAT_3
                ),
                List.of(
                        CustomerOrderConsts.CUSTOMER_ORDER_MIZUHASHI_PARSEE_0,
                        CustomerOrderConsts.CUSTOMER_ORDER_MIZUHASHI_PARSEE_1,
                        CustomerOrderConsts.CUSTOMER_ORDER_MIZUHASHI_PARSEE_2,
                        CustomerOrderConsts.CUSTOMER_ORDER_MIZUHASHI_PARSEE_3,
                        CustomerOrderConsts.CUSTOMER_ORDER_MIZUHASHI_PARSEE_4,
                        CustomerOrderConsts.CUSTOMER_ORDER_MIZUHASHI_PARSEE_5
                ),
                List.of(
                        RoleDescriptionConsts.ROLE_MIZUHASHI_PARSEE_DESCRIPTION_0,
                        RoleDescriptionConsts.ROLE_MIZUHASHI_PARSEE_DESCRIPTION_1,
                        RoleDescriptionConsts.ROLE_MIZUHASHI_PARSEE_DESCRIPTION_2
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_MIZUHASHI_PARSEE_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_MIZUHASHI_PARSEE_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_MIZUHASHI_PARSEE_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_MIZUHASHI_PARSEE_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_MIZUHASHI_PARSEE_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_MIZUHASHI_PARSEE_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_MIZUHASHI_PARSEE_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_MIZUHASHI_PARSEE_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_MIZUHASHI_PARSEE_EVALUATION_SEENREPELL
                )
        );

        provider.addRare(NPCRoleTypes.HOSHIGUMA_YUGI,
                new CustomerBudget(600, 1000),
                List.of(
                        FoodProperties.LEGENDARY,
                        FoodProperties.GOOD_WITH_ALCOHOL,
                        FoodProperties.JAPANESE_STYLE,
                        FoodProperties.SIGNATURE,
                        FoodProperties.POWER_SURGE,
                        FoodProperties.FLAMING,
                        FoodProperties.LARGE_PARTITION
                ),
                List.of(
                        FoodProperties.BIZARRE,
                        FoodProperties.PETITE
                ),
                List.of(
                        BeverageProperties.HIGH_ALCOHOL,
                        BeverageProperties.SAKE,
                        BeverageProperties.BEER,
                        BeverageProperties.CLASSICAL
                ),
                List.of(
                        RoleChatConsts.ROLE_HOSHIGUMA_YUGI_CHAT_0,
                        RoleChatConsts.ROLE_HOSHIGUMA_YUGI_CHAT_1,
                        RoleChatConsts.ROLE_HOSHIGUMA_YUGI_CHAT_2,
                        RoleChatConsts.ROLE_HOSHIGUMA_YUGI_CHAT_3
                ),
                List.of(
                        CustomerOrderConsts.CUSTOMER_ORDER_HOSHIGUMA_YUGI_0,
                        CustomerOrderConsts.CUSTOMER_ORDER_HOSHIGUMA_YUGI_1,
                        CustomerOrderConsts.CUSTOMER_ORDER_HOSHIGUMA_YUGI_2,
                        CustomerOrderConsts.CUSTOMER_ORDER_HOSHIGUMA_YUGI_3,
                        CustomerOrderConsts.CUSTOMER_ORDER_HOSHIGUMA_YUGI_4,
                        CustomerOrderConsts.CUSTOMER_ORDER_HOSHIGUMA_YUGI_5
                ),
                List.of(
                        RoleDescriptionConsts.ROLE_HOSHIGUMA_YUGI_DESCRIPTION_0,
                        RoleDescriptionConsts.ROLE_HOSHIGUMA_YUGI_DESCRIPTION_1,
                        RoleDescriptionConsts.ROLE_HOSHIGUMA_YUGI_DESCRIPTION_2
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_HOSHIGUMA_YUGI_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_HOSHIGUMA_YUGI_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_HOSHIGUMA_YUGI_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_HOSHIGUMA_YUGI_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_HOSHIGUMA_YUGI_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_HOSHIGUMA_YUGI_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_HOSHIGUMA_YUGI_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_HOSHIGUMA_YUGI_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_HOSHIGUMA_YUGI_EVALUATION_SEENREPELL
                )
        );

        provider.addRare(NPCRoleTypes.KOMEIJI_SATORI,
                new CustomerBudget(500, 600),
                List.of(
                        FoodProperties.HOMESTYLE,
                        FoodProperties.SWEET,
                        FoodProperties.POWER_SURGE,
                        FoodProperties.PETITE,
                        FoodProperties.DREAMLIKE,
                        FoodProperties.LOCAL_SPECIALTY
                ),
                List.of(
                        FoodProperties.MOUNTAIN_DELICACY,
                        FoodProperties.FIERY,
                        FoodProperties.BIZARRE,
                        FoodProperties.LARGE_PARTITION
                ),
                List.of(
                        BeverageProperties.ALCOHOL_FREE,
                        BeverageProperties.BITTER,
                        BeverageProperties.BUBBLE,
                        BeverageProperties.REFRESHING
                ),
                List.of(
                        RoleChatConsts.ROLE_KOMEIJI_SATORI_CHAT_0,
                        RoleChatConsts.ROLE_KOMEIJI_SATORI_CHAT_1,
                        RoleChatConsts.ROLE_KOMEIJI_SATORI_CHAT_2,
                        RoleChatConsts.ROLE_KOMEIJI_SATORI_CHAT_3
                ),
                List.of(
                        CustomerOrderConsts.CUSTOMER_ORDER_KOMEIJI_SATORI_0,
                        CustomerOrderConsts.CUSTOMER_ORDER_KOMEIJI_SATORI_1,
                        CustomerOrderConsts.CUSTOMER_ORDER_KOMEIJI_SATORI_2,
                        CustomerOrderConsts.CUSTOMER_ORDER_KOMEIJI_SATORI_3,
                        CustomerOrderConsts.CUSTOMER_ORDER_KOMEIJI_SATORI_4,
                        CustomerOrderConsts.CUSTOMER_ORDER_KOMEIJI_SATORI_5
                ),
                List.of(
                        RoleDescriptionConsts.ROLE_KOMEIJI_SATORI_DESCRIPTION_0,
                        RoleDescriptionConsts.ROLE_KOMEIJI_SATORI_DESCRIPTION_1,
                        RoleDescriptionConsts.ROLE_KOMEIJI_SATORI_DESCRIPTION_2
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_KOMEIJI_SATORI_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_KOMEIJI_SATORI_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_KOMEIJI_SATORI_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_KOMEIJI_SATORI_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_KOMEIJI_SATORI_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_KOMEIJI_SATORI_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_KOMEIJI_SATORI_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_KOMEIJI_SATORI_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_KOMEIJI_SATORI_EVALUATION_SEENREPELL
                )
        );

        provider.addRare(NPCRoleTypes.KAENBYOU_RIN,
                new CustomerBudget(500, 700),
                List.of(
                        FoodProperties.AQUATIC_PRODUCTS,
                        FoodProperties.OCEAN_FLAVOR,
                        FoodProperties.UMAMI,
                        FoodProperties.SWEET,
                        FoodProperties.BIZARRE,
                        FoodProperties.DREAMLIKE
                ),
                List.of(
                        FoodProperties.RAW,
                        FoodProperties.FIERY
                ),
                List.of(
                        BeverageProperties.LOW_ALCOHOL,
                        BeverageProperties.SAKE
                ),
                List.of(
                        RoleChatConsts.ROLE_KAENBYOU_RIN_CHAT_0,
                        RoleChatConsts.ROLE_KAENBYOU_RIN_CHAT_1,
                        RoleChatConsts.ROLE_KAENBYOU_RIN_CHAT_2,
                        RoleChatConsts.ROLE_KAENBYOU_RIN_CHAT_3
                ),
                List.of(
                        CustomerOrderConsts.CUSTOMER_ORDER_KAENBYOU_RIN_0,
                        CustomerOrderConsts.CUSTOMER_ORDER_KAENBYOU_RIN_1,
                        CustomerOrderConsts.CUSTOMER_ORDER_KAENBYOU_RIN_2,
                        CustomerOrderConsts.CUSTOMER_ORDER_KAENBYOU_RIN_3,
                        CustomerOrderConsts.CUSTOMER_ORDER_KAENBYOU_RIN_4,
                        CustomerOrderConsts.CUSTOMER_ORDER_KAENBYOU_RIN_5
                ),
                List.of(
                        RoleDescriptionConsts.ROLE_KAENBYOU_RIN_DESCRIPTION_0,
                        RoleDescriptionConsts.ROLE_KAENBYOU_RIN_DESCRIPTION_1,
                        RoleDescriptionConsts.ROLE_KAENBYOU_RIN_DESCRIPTION_2
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_KAENBYOU_RIN_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_KAENBYOU_RIN_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_KAENBYOU_RIN_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_KAENBYOU_RIN_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_KAENBYOU_RIN_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_KAENBYOU_RIN_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_KAENBYOU_RIN_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_KAENBYOU_RIN_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_KAENBYOU_RIN_EVALUATION_SEENREPELL
                )
        );

        provider.addRare(NPCRoleTypes.REIUJI_UTSUH,
                new CustomerBudget(500, 800),
                List.of(
                        FoodProperties.GREASY,
                        FoodProperties.SALTY,
                        FoodProperties.FIERY,
                        FoodProperties.POWER_SURGE,
                        FoodProperties.SPICY
                ),
                List.of(
                        FoodProperties.LIGHT,
                        FoodProperties.MUSHROOMS
                ),
                List.of(
                        BeverageProperties.MID_ALCOHOL,
                        BeverageProperties.CAN_HEATED,
                        BeverageProperties.COCKTAIL
                ),
                List.of(
                        RoleChatConsts.ROLE_REIUJI_UTSUH_CHAT_0,
                        RoleChatConsts.ROLE_REIUJI_UTSUH_CHAT_1,
                        RoleChatConsts.ROLE_REIUJI_UTSUH_CHAT_2,
                        RoleChatConsts.ROLE_REIUJI_UTSUH_CHAT_3
                ),
                List.of(
                        CustomerOrderConsts.CUSTOMER_ORDER_REIUJI_UTSUH_0,
                        CustomerOrderConsts.CUSTOMER_ORDER_REIUJI_UTSUH_1,
                        CustomerOrderConsts.CUSTOMER_ORDER_REIUJI_UTSUH_2,
                        CustomerOrderConsts.CUSTOMER_ORDER_REIUJI_UTSUH_3,
                        CustomerOrderConsts.CUSTOMER_ORDER_REIUJI_UTSUH_4,
                        CustomerOrderConsts.CUSTOMER_ORDER_REIUJI_UTSUH_5
                ),
                List.of(
                        RoleDescriptionConsts.ROLE_REIUJI_UTSUH_DESCRIPTION_0,
                        RoleDescriptionConsts.ROLE_REIUJI_UTSUH_DESCRIPTION_1,
                        RoleDescriptionConsts.ROLE_REIUJI_UTSUH_DESCRIPTION_2
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_REIUJI_UTSUH_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_REIUJI_UTSUH_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_REIUJI_UTSUH_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_REIUJI_UTSUH_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_REIUJI_UTSUH_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_REIUJI_UTSUH_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_REIUJI_UTSUH_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_REIUJI_UTSUH_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_REIUJI_UTSUH_EVALUATION_SEENREPELL
                )
        );

    }


    public static void komeiji_koishi(AbstractCustomerProvider provider) {
        provider.addRare(NPCRoleTypes.KOMEIJI_KOISHI,
                new CustomerBudget(800, 1200),
                List.of(
                        FoodProperties.SALTY,
                        FoodProperties.SWEET,
                        FoodProperties.RAW,
                        FoodProperties.BIZARRE,
                        FoodProperties.DREAMLIKE
                ),
                List.of(),
                List.of(
                        BeverageProperties.HIGH_ALCOHOL,
                        BeverageProperties.SOJU,
                        BeverageProperties.BITTER,
                        BeverageProperties.BUBBLE
                ),
                List.of(
                        RoleChatConsts.ROLE_KOMEIJI_KOISHI_CHAT_0,
                        RoleChatConsts.ROLE_KOMEIJI_KOISHI_CHAT_1,
                        RoleChatConsts.ROLE_KOMEIJI_KOISHI_CHAT_2,
                        RoleChatConsts.ROLE_KOMEIJI_KOISHI_CHAT_3
                ),
                List.of(
                        CustomerOrderConsts.CUSTOMER_ORDER_KOMEIJI_KOISHI_0,
                        CustomerOrderConsts.CUSTOMER_ORDER_KOMEIJI_KOISHI_1,
                        CustomerOrderConsts.CUSTOMER_ORDER_KOMEIJI_KOISHI_2,
                        CustomerOrderConsts.CUSTOMER_ORDER_KOMEIJI_KOISHI_3,
                        CustomerOrderConsts.CUSTOMER_ORDER_KOMEIJI_KOISHI_4,
                        CustomerOrderConsts.CUSTOMER_ORDER_KOMEIJI_KOISHI_5
                ),
                List.of(
                        RoleDescriptionConsts.ROLE_KOMEIJI_KOISHI_DESCRIPTION_0
                ),
                new CustomerEvaluation(
                        CustomerEvaluationConsts.CUSTOMER_KOMEIJI_KOISHI_EVALUATION_EXBAD,
                        CustomerEvaluationConsts.CUSTOMER_KOMEIJI_KOISHI_EVALUATION_BAD,
                        CustomerEvaluationConsts.CUSTOMER_KOMEIJI_KOISHI_EVALUATION_NORM,
                        CustomerEvaluationConsts.CUSTOMER_KOMEIJI_KOISHI_EVALUATION_GOOD,
                        CustomerEvaluationConsts.CUSTOMER_KOMEIJI_KOISHI_EVALUATION_EXGOOD,
                        CustomerEvaluationConsts.CUSTOMER_KOMEIJI_KOISHI_EVALUATION_LACKMONEYANGRY,
                        CustomerEvaluationConsts.CUSTOMER_KOMEIJI_KOISHI_EVALUATION_LACKMONEYNORMAL,
                        CustomerEvaluationConsts.CUSTOMER_KOMEIJI_KOISHI_EVALUATION_REPELL,
                        CustomerEvaluationConsts.CUSTOMER_KOMEIJI_KOISHI_EVALUATION_SEENREPELL
                )
        );
    }
}
