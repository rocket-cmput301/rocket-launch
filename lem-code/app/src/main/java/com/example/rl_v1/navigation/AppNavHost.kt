package com.example.rl_v1.navigation

import android.net.Uri
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.example.rl_v1.ui.theme.components.campsiteFromQr
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.rl_v1.model.ModeratedImageItem
import com.example.rl_v1.model.UserRole
import com.example.rl_v1.model.UserStatus
import com.example.rl_v1.repository.AdminImageModerationRepository
import com.example.rl_v1.repository.ImageRepository
import com.example.rl_v1.ui.theme.components.BottomTab
import com.example.rl_v1.ui.theme.screens.CampsiteEditScreen
import com.example.rl_v1.ui.theme.screens.CampsiteRegistrationScreen
import com.example.rl_v1.ui.theme.screens.LotteryRegistrationScreen
import com.example.rl_v1.ui.theme.screens.activity.ActivityScreen
import com.example.rl_v1.ui.theme.screens.admin.AdminCampsitesScreen
import com.example.rl_v1.ui.theme.screens.admin.AdminNotificationLogsScreen
import com.example.rl_v1.ui.theme.screens.admin.AdminMessageLogsScreen
import com.example.rl_v1.ui.theme.screens.admin.AdminRatingsScreen
import com.example.rl_v1.ui.theme.screens.explore.ReviewsScreen
import com.example.rl_v1.ui.theme.screens.admin.AdminImagesScreen
import com.example.rl_v1.ui.theme.screens.admin.AdminProfilesScreen
import com.example.rl_v1.ui.theme.screens.admin.AdminScreen
import com.example.rl_v1.ui.theme.screens.explore.CampsiteDetailsScreen
import com.example.rl_v1.ui.theme.screens.explore.CampsiteSelectScreen
import com.example.rl_v1.ui.theme.screens.explore.ExploreScreen
import com.example.rl_v1.ui.theme.screens.explore.MakeFilterScreen
import com.example.rl_v1.ui.theme.screens.inbox.ConversationScreen
import com.example.rl_v1.ui.theme.screens.inbox.InboxScreen
import com.example.rl_v1.ui.theme.screens.owner.OwnerAnnouncementScreen
import com.example.rl_v1.ui.theme.screens.owner.OwnerCampsitesScreen
import com.example.rl_v1.ui.theme.screens.owner.OwnerJoinLotteryScreen
import com.example.rl_v1.ui.theme.screens.owner.OwnerLotteryListScreen
import com.example.rl_v1.ui.theme.screens.owner.OwnerLotteryUpdateScreen
import com.example.rl_v1.ui.theme.screens.owner.OwnerSelectedLotteryScreen
import com.example.rl_v1.ui.theme.screens.owner.OwnerSentNotificationsScreen
import com.example.rl_v1.ui.theme.screens.profile.AccessibilityScreen
import com.example.rl_v1.ui.theme.screens.profile.PersonalInfo
import com.example.rl_v1.ui.theme.screens.profile.PersonalInformationScreen
import com.example.rl_v1.ui.theme.screens.profile.ProfilePictureScreen
import com.example.rl_v1.ui.theme.screens.profile.ProfileScreen
import com.example.rl_v1.ui.theme.screens.reservation.ReservationConfirmedScreen
import com.example.rl_v1.ui.theme.screens.reservation.SelectDatesScreen
import com.example.rl_v1.ui.theme.viewmodel.CampsiteViewModel
import com.example.rl_v1.ui.theme.viewmodel.UserViewModel
import kotlinx.coroutines.launch

private val idArgument = listOf(
    navArgument("id") { type = NavType.StringType }
)

/**
 * All the app's screens and how to move between them. Starts on the Explore tab.
 * @param navController The navigation controller.
 * @param onSignedOutToWelcome Callback when the user signs out.
 * @param modifier Modifier for styling.
 * @param vm The campsite view model.
 * @param userViewModel The user view model.
 */
@Composable
fun AppNavHost(
    navController: NavHostController,
    onSignedOutToWelcome: () -> Unit = {},
    modifier: Modifier = Modifier,
    vm: CampsiteViewModel,
    userViewModel: UserViewModel = viewModel()
) {
    val userUiState by userViewModel.uiState.collectAsStateWithLifecycle()
    val currentProfile = userUiState.profile
    val isActiveUser = currentProfile?.status == UserStatus.ACTIVE
    val isAdmin =
        isActiveUser && currentProfile?.role?.contains(UserRole.ADMIN) == true

    val currentPersonalInfo = remember(
        currentProfile?.name,
        currentProfile?.email,
        currentProfile?.phone
    ) {
        PersonalInfo(
            name = currentProfile?.name.orEmpty(),
            email = currentProfile?.email.orEmpty(),
            phone = currentProfile?.phone.orEmpty()
        )
    }

    val imageRepository: ImageRepository = remember {
        AdminImageModerationRepository()
    }
    val coroutineScope = rememberCoroutineScope()

    NavHost(
        navController = navController,
        startDestination = BottomTab.Explore.name,
        modifier = modifier
    ) {
        /* EXPLORE */

        composable(BottomTab.Explore.name) {
            val context = LocalContext.current
            val all by vm.allCampsites.collectAsStateWithLifecycle()

            // Opens the camera scanner; when it reads a code, open that campsite's details
            val scanner = rememberLauncherForActivityResult(ScanContract()) { result ->
                val scanned = result.contents       // null if the scan was cancelled
                if (scanned != null) {
                    val campsite = campsiteFromQr(scanned, all)
                    if (campsite != null) {
                        navController.navigate("${Routes.CAMPSITE_DETAILS}/${campsite.id}")
                    } else {
                        Toast.makeText(context, "That QR code isn't a campsite in this app.", Toast.LENGTH_SHORT).show()
                    }
                }
            }

            ExploreScreen(
                vm = vm,
                onSwipeUp = {
                    navController.navigate(Routes.CAMPSITE_SELECT)
                },
                onOpenFilters = {
                    navController.navigate(Routes.FILTERS)
                },
                onCampsiteClick = { id ->
                    navController.navigate(
                        "${Routes.CAMPSITE_DETAILS}/${Uri.encode(id)}"
                    )
                },
                onScanQr = {                                                        //scan a campsite's QR code
                    val options = ScanOptions()
                    options.setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                    options.setPrompt("Point the camera at a campsite's QR code")
                    options.setBeepEnabled(false)
                    scanner.launch(options)
                }
            )
        }

        composable(Routes.FILTERS) {
            val filters by vm.filters.collectAsStateWithLifecycle()

            MakeFilterScreen(
                initialDistance = filters.distanceFilter,
                initialDates = filters.dates,
                initialGuests = filters.numGuests ?: 0,
                initialPreferences = filters.preferences ?: emptyList(),
                confirmFilters = { distanceFilter, dates, numGuests, preferences, _ ->
                    vm.setFilters(
                        distanceFilter = distanceFilter,
                        dates = dates,
                        numGuests = numGuests,
                        preferences = preferences
                    )
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = Routes.CAMPSITE_SELECT,
            enterTransition = { slideInVertically { it } },
            exitTransition = { fadeOut() },
            popExitTransition = { slideOutVertically { it } }
        ) {
            CampsiteSelectScreen(
                vm = vm,
                onBack = { navController.popBackStack() },
                onCampsiteClick = { id ->
                    navController.navigate(
                        "${Routes.CAMPSITE_DETAILS}/${Uri.encode(id)}"
                    )
                }
            )
        }
        composable("${Routes.CAMPSITE_DETAILS}/{id}", arguments = idArgument) { entry ->
            val id = entry.arguments?.getString("id")
            val all by vm.allCampsites.collectAsStateWithLifecycle()
            val message by vm.message.collectAsStateWithLifecycle()
            val campsite = all.firstOrNull { it.id == id }
            val myReservations by vm.entrantReservations.collectAsStateWithLifecycle()
            val correspondingLotteries = campsite?.id?.let { id ->      //pass all the lotteries this campsite may be associated with
                vm.callFindAssociatedLotteries(campsiteID = id)
            }
            if (campsite != null) {
                val lots by correspondingLotteries      //collect flow data
                    ?.collectAsStateWithLifecycle(initialValue = emptyList())
                    ?: remember { mutableStateOf(emptyList()) }

                val lotNames = lots.associate { lottery ->
                    lottery.id to lottery.campsiteIds.mapNotNull { campsiteId ->
                        all.firstOrNull {it.id == campsiteId}?.name
                    }

                }
                CampsiteDetailsScreen(
                    correspondingLots = lots,
                    lotNames = lotNames,
                    message = message,
                    campsite = campsite,
                    onBack = { navController.popBackStack() },
                    canRate = vm.canRateCampsite(campsite.id, myReservations),          //rate a campsite
                    onRate = { stars -> vm.rateCampsite(campsite.id, stars) },
                    onPostReview = { stars, review ->                                    //post a review
                        vm.postReview(campsite.id, stars, review)
                    },
                    onReviewsClick = { navController.navigate("${Routes.REVIEWS}/${campsite.id}") },
                    onJoin = { lotId ->
                        vm.callJoinLottery(lotId){
                            navController.navigate(BottomTab.Activity.name) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                )
            }
        }

        composable("${Routes.REVIEWS}/{id}", arguments = idArgument) { entry ->          //campsite reviews
            val id = entry.arguments?.getString("id") ?: ""
            ReviewsScreen(
                vm = vm,
                campsiteId = id,
                onBack = { navController.popBackStack() }
            )
        }

        /* RESERVATIONS */

        composable(
            "${Routes.SELECT_DATES}/{id}",
            arguments = idArgument
        ) { entry ->
            // This route receives a lottery ID, not a campsite ID.
            val lotteryId = entry.arguments?.getString("id")
            val all by vm.allCampsites.collectAsStateWithLifecycle()
            val message by vm.message.collectAsStateWithLifecycle()
            val selectedLotteries by vm.userWonLotteries.collectAsStateWithLifecycle()

            val correspondingLottery = selectedLotteries.find {
                it.id == lotteryId
            }
            val campsites = all.filter {
                correspondingLottery?.campsiteIds?.contains(it.id) == true
            }

            LaunchedEffect(Unit) {
                vm.clearMessage()
            }

            SelectDatesScreen(
                campsites = campsites,
                message = message,
                onBack = { navController.popBackStack() },
                onConfirm = { selectedSite, checkIn, checkOut, guests ->
                    vm.book(selectedSite, checkIn, checkOut, guests) { reservation ->
                        navController.navigate(
                            "${Routes.RESERVATION_CONFIRMED}/${Uri.encode(reservation.id)}"
                        ) {
                            // Back should not reopen the date picker.
                            popUpTo("${Routes.SELECT_DATES}/{id}") {
                                inclusive = true
                            }
                        }
                    }
                }
            )
        }

        composable(
            "${Routes.RESERVATION_CONFIRMED}/{id}",
            arguments = idArgument
        ) { entry ->
            val id = entry.arguments?.getString("id")
            val reservations by vm.entrantReservations.collectAsStateWithLifecycle()
            val all by vm.allCampsites.collectAsStateWithLifecycle()
            val message by vm.message.collectAsStateWithLifecycle()

            LaunchedEffect(Unit) {
                vm.clearMessage()
            }

            val reservation = reservations.firstOrNull { it.id == id }
            val campsiteName =
                all.firstOrNull { it.id == reservation?.campsiteId }?.name
                    ?: "Campsite"

            ReservationConfirmedScreen(
                reservation = reservation,
                campsiteName = campsiteName,
                canCancel = reservation != null && vm.canCancel(reservation),
                onCancel = {
                    reservation?.let { vm.cancel(it) }
                },
                message = message,
                onDone = {
                    val previousRoute = navController.previousBackStackEntry
                        ?.destination
                        ?.route
                        ?.substringBefore("?")

                    if (previousRoute == BottomTab.Activity.name) {
                        navController.popBackStack()
                    } else {
                        navController.popBackStack(
                            BottomTab.Explore.name,
                            inclusive = false
                        )
                    }
                }
            )
        }

        /* OWNER */

        composable(Routes.CAMPSITE_REGISTRATION) {
            CampsiteRegistrationScreen(
                vm = vm,
                onBack = { navController.popBackStack() },
                onDone = { navController.popBackStack() }
            )
        }

        composable(Routes.LOTTERY_REGISTER) {
            LotteryRegistrationScreen(
                vm = vm,
                onBack = { navController.popBackStack() },
                onDone = { navController.popBackStack() }
            )
        }

        composable(Routes.OWNER_CAMPSITES) {
            OwnerCampsitesScreen(
                vm = vm,
                onBack = { navController.popBackStack() },
                onPublish = {
                    navController.navigate(Routes.CAMPSITE_REGISTRATION)
                },
                onEdit = { id ->
                    navController.navigate("${Routes.OWNER_EDIT}/$id")
                },
                onCreateLottery = {
                    navController.navigate(Routes.LOTTERY_REGISTER)
                },
                onJoinLottery = {
                    navController.navigate(Routes.LOTTERY_JOIN)
                },
                onMessage = { id ->
                    navController.navigate("${Routes.CONVERSATION}/$id")
                },
                onViewSent = {
                    navController.navigate(Routes.SENT_NOTIFICATIONS)
                },
                onViewWaitlist = { lotteryId ->
                    navController.navigate("${Routes.LOTTERY_WAITLIST}/$lotteryId")
                },
                onUpdate = { lotteryId ->
                    navController.navigate("${Routes.LOTTERY_UPDATE}/$lotteryId")
                },
                onViewDetails = { lotteryId ->
                    navController.navigate("${Routes.LOTTERY_DETAILS}/$lotteryId")
                }
            )
        }

        composable(Routes.LOTTERY_JOIN) {
            OwnerJoinLotteryScreen(
                vm = vm,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            "${Routes.OWNER_EDIT}/{id}",
            arguments = idArgument
        ) { entry ->
            val id = entry.arguments?.getString("id")
            val mine by vm.ownerCampsites.collectAsStateWithLifecycle()
            val campsite = mine.firstOrNull { it.id == id }
            val editMessage by vm.message.collectAsStateWithLifecycle()

            LaunchedEffect(Unit) {
                vm.clearMessage()
            }

            if (campsite != null) {
                CampsiteEditScreen(
                    campsite = campsite,
                    onSave = { edited ->
                        vm.update(edited) {
                            navController.popBackStack()
                        }
                    },
                    onCancel = { navController.popBackStack() },
                    onSaveWithImage = { edited, newImage ->
                        vm.update(edited, newImage) {
                            navController.popBackStack()
                        }
                    },
                    message = editMessage
                )
            }
        }

        composable(
            "${Routes.LOTTERY_WAITLIST}/{id}",
            arguments = idArgument
        ) { entry ->
            val id = entry.arguments?.getString("id")
            val mine by vm.ownerOwnedLotteries.collectAsStateWithLifecycle()
            val lottery = mine.firstOrNull { it.id == id }

            if (lottery != null) {
                OwnerLotteryListScreen(
                    vm = vm,
                    lottery = lottery,
                    onBack = { navController.popBackStack() },
                    onSend = {
                        navController.navigate(
                            "${Routes.LOTTERY_ANNOUNCE}/${lottery.id}"
                        )
                    }
                )
            }
        }

        composable(
            "${Routes.LOTTERY_DETAILS}/{id}",
            arguments = idArgument
        ) { entry ->
            val id = entry.arguments?.getString("id")
            val mine by vm.ownerOwnedLotteries.collectAsStateWithLifecycle()
            val lotteryFound = mine.firstOrNull { it.id == id }

            if (lotteryFound != null) {
                OwnerSelectedLotteryScreen(
                    vm = vm,
                    lottery = lotteryFound,
                    onBack = { navController.popBackStack() },
                    onUpdate = { lotteryId ->
                        navController.navigate(
                            "${Routes.LOTTERY_UPDATE}/$lotteryId"
                        )
                    },
                    onViewWaitlist = { lotteryId ->
                        navController.navigate(
                            "${Routes.LOTTERY_WAITLIST}/$lotteryId"
                        )
                    },
                    onSend = {
                        navController.navigate(
                            "${Routes.LOTTERY_ANNOUNCE}/${lotteryFound.id}"
                        )
                    },
                    onViewSent = {
                        navController.navigate(Routes.SENT_NOTIFICATIONS)
                    },
                    onMessage = { reservationId ->
                        navController.navigate(
                            "${Routes.CONVERSATION}/$reservationId"
                        )
                    }
                )
            }
        }

        composable(Routes.SENT_NOTIFICATIONS) {
            OwnerSentNotificationsScreen(
                vm = vm,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            "${Routes.LOTTERY_ANNOUNCE}/{id}",
            arguments = idArgument
        ) { entry ->
            val id = entry.arguments?.getString("id")
            val mine by vm.ownerOwnedLotteries.collectAsStateWithLifecycle()
            val lotteryFound = mine.firstOrNull { it.id == id }

            if (lotteryFound != null) {
                OwnerAnnouncementScreen(
                    vm = vm,
                    lottery = lotteryFound,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable(
            "${Routes.LOTTERY_UPDATE}/{id}",
            arguments = idArgument
        ) { entry ->
            val id = entry.arguments?.getString("id")
            val mine by vm.ownerOwnedLotteries.collectAsStateWithLifecycle()
            val lotteryFound = mine.firstOrNull { it.id == id }

            if (lotteryFound != null) {
                OwnerLotteryUpdateScreen(
                    vm = vm,
                    targetLottery = lotteryFound,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        /* ADMIN */

        composable(BottomTab.Admin.name) {
            LaunchedEffect(isAdmin, userUiState.isLoading) {
                if (!userUiState.isLoading && !isAdmin) {
                    navController.navigate(BottomTab.Explore.name) {
                        popUpTo(BottomTab.Explore.name) {
                            inclusive = false
                        }
                        launchSingleTop = true
                    }
                }
            }

            if (isAdmin) {
                AdminScreen(
                    onManageProfiles = {
                        navController.navigate(Routes.ADMIN_PROFILES)
                    },
                    onManageCampsites = {
                        navController.navigate(Routes.ADMIN_CAMPSITES)
                    },
                    onManageImages = {
                        navController.navigate(Routes.ADMIN_IMAGES)
                    },
                    onModerateReviewsAndRatings = {
                        navController.navigate(Routes.ADMIN_RATINGS)
                    },
                    onViewNotificationLogs = {
                        navController.navigate(Routes.ADMIN_NOTIFICATION_LOGS)
                    },
                    onViewMessageLogs = {
                        navController.navigate(Routes.ADMIN_MESSAGE_LOGS)
                    }
                )
            }
        }

        composable(Routes.ADMIN_PROFILES) {
            val allUsers by userViewModel.allUsers.collectAsStateWithLifecycle()
            val isLoadingUsers by userViewModel.isLoadingUsers.collectAsStateWithLifecycle()
            val usersErrorMessage by userViewModel.usersErrorMessage.collectAsStateWithLifecycle()
            val allCampsites by vm.allCampsites.collectAsStateWithLifecycle()

            LaunchedEffect(isAdmin, userUiState.isLoading) {
                if (!userUiState.isLoading && !isAdmin) {
                    navController.navigate(BottomTab.Explore.name) {
                        popUpTo(BottomTab.Explore.name) {
                            inclusive = false
                        }
                        launchSingleTop = true
                    }
                }
            }

            if (isAdmin) {
                AdminProfilesScreen(
                    users = allUsers,
                    allCampsites = allCampsites,
                    currentUserId = currentProfile?.userId,
                    isLoading = isLoadingUsers,
                    errorMessage = usersErrorMessage,
                    onLoadUsers = {
                        userViewModel.loadAllUsers()
                    },
                    onToggleRemoved = { targetUserId, removed, onResult ->
                        userViewModel.setProfileRemovedByAdmin(
                            targetUserId,
                            removed,
                            onResult
                        )
                    },
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable(Routes.ADMIN_CAMPSITES) {
            val allCampsites by vm.allCampsites.collectAsStateWithLifecycle()
            val allUsers by userViewModel.allUsers.collectAsStateWithLifecycle()
            val isLoadingUsers by userViewModel.isLoadingUsers.collectAsStateWithLifecycle()
            val campsiteMessage by vm.message.collectAsStateWithLifecycle()

            LaunchedEffect(isAdmin, userUiState.isLoading) {
                if (!userUiState.isLoading && !isAdmin) {
                    navController.navigate(BottomTab.Explore.name) {
                        popUpTo(BottomTab.Explore.name) {
                            inclusive = false
                        }
                        launchSingleTop = true
                    }
                }
            }

            if (isAdmin) {
                LaunchedEffect(Unit) {
                    userViewModel.loadAllUsers()
                }

                AdminCampsitesScreen(
                    campsites = allCampsites,
                    users = allUsers,
                    statusMessage = campsiteMessage,
                    isRefreshing = isLoadingUsers,
                    onRefresh = { userViewModel.loadAllUsers() },
                    onToggleRemoved = { campsiteId, removed, onResult ->
                        vm.setCampsiteRemovedByAdmin(
                            campsiteId,
                            removed,
                            onResult
                        )
                    },
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable(Routes.ADMIN_IMAGES) {
            val allCampsites by vm.allCampsites.collectAsStateWithLifecycle()
            val allUsers by userViewModel.allUsers.collectAsStateWithLifecycle()

            LaunchedEffect(isAdmin, userUiState.isLoading) {
                if (!userUiState.isLoading && !isAdmin) {
                    navController.navigate(BottomTab.Explore.name) {
                        popUpTo(BottomTab.Explore.name) {
                            inclusive = false
                        }
                        launchSingleTop = true
                    }
                }
            }

            if (isAdmin) {
                var images by remember {
                    mutableStateOf<List<ModeratedImageItem>>(emptyList())
                }
                var isLoadingImages by remember {
                    mutableStateOf(false)
                }
                var imagesErrorMessage by remember {
                    mutableStateOf<String?>(null)
                }

                val loadImages: () -> Unit = {
                    if (!isLoadingImages) {
                        coroutineScope.launch {
                            isLoadingImages = true
                            imagesErrorMessage = null
                            imageRepository.loadAllImages()
                                .onSuccess { loaded ->
                                    images = loaded
                                }
                                .onFailure { throwable ->
                                    imagesErrorMessage =
                                        throwable.localizedMessage
                                            ?: "Failed to load storage images."
                                }
                            isLoadingImages = false
                        }
                    }
                }

                AdminImagesScreen(
                    images = images,
                    campsites = allCampsites,
                    users = allUsers,
                    isLoading = isLoadingImages,
                    errorMessage = imagesErrorMessage,
                    onLoadImages = loadImages,
                    onRemoveImage = { item, onResult ->
                        coroutineScope.launch {
                            val result = imageRepository.removeImage(item)
                            if (result.isSuccess) {
                                images = images.filterNot {
                                    it.fullPath == item.fullPath
                                }
                            }
                            onResult(result)
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable(Routes.ADMIN_RATINGS) {                                              //remove ratings (admin)
            LaunchedEffect(isAdmin, userUiState.isLoading) {
                if (!userUiState.isLoading && !isAdmin) {
                    navController.navigate(BottomTab.Explore.name) {
                        popUpTo(BottomTab.Explore.name) { inclusive = false }
                        launchSingleTop = true
                    }
                }
            }

            if (isAdmin) {
                AdminRatingsScreen(
                    vm = vm,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable(Routes.ADMIN_NOTIFICATION_LOGS) {                                    //notification logs (admin)
            AdminNotificationLogsScreen(
                vm = vm,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.ADMIN_MESSAGE_LOGS) {                                         //message logs (admin)
            LaunchedEffect(isAdmin, userUiState.isLoading) {
                if (!userUiState.isLoading && !isAdmin) {
                    navController.navigate(BottomTab.Explore.name) {
                        popUpTo(BottomTab.Explore.name) { inclusive = false }
                        launchSingleTop = true
                    }
                }
            }

            if (isAdmin) {
                AdminMessageLogsScreen(
                    vm = vm,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        /* OTHER TABS */

        composable(
            route = "${BottomTab.Activity.name}?reservations={reservations}",
            arguments = listOf(
                navArgument("reservations") {
                    type = NavType.BoolType
                    defaultValue = false
                }
            )
        ) { entry ->
            val wonLotteries by vm.userWonLotteries.collectAsStateWithLifecycle()

            ActivityScreen(
                vm = vm,
                initiallyShowReservations =
                    entry.arguments?.getBoolean("reservations") ?: false,
                onBook = { lotteryId ->
                    val correspondingLottery = wonLotteries.firstOrNull {
                        it.id == lotteryId
                    }

                    if (correspondingLottery != null) {
                        navController.navigate(
                            "${Routes.SELECT_DATES}/${Uri.encode(correspondingLottery.id)}"
                        )
                    }
                },
                onOpenReservation = { id ->
                    navController.navigate(
                        "${Routes.RESERVATION_CONFIRMED}/${Uri.encode(id)}"
                    )
                }
            )
        }

        composable(BottomTab.Inbox.name) {
            InboxScreen(
                vm,
                onMessage = { id ->
                    navController.navigate(
                        "${Routes.CONVERSATION}/${Uri.encode(id)}"
                    )
                },
                notificationsEnabled = currentProfile?.notificationsEnabled ?: true           //opt out of notifications
            )
        }

        composable(
            "${Routes.CONVERSATION}/{id}",
            arguments = idArgument
        ) { entry ->
            val id = entry.arguments?.getString("id")
            val asOwner by vm.ownerReservations.collectAsStateWithLifecycle()
            val asEntrant by vm.entrantReservations.collectAsStateWithLifecycle()
            val all by vm.allCampsites.collectAsStateWithLifecycle()
            val reservation = (asOwner + asEntrant).firstOrNull {
                it.id == id
            }

            if (reservation != null) {
                val campsiteName =
                    all.firstOrNull { it.id == reservation.campsiteId }?.name
                        ?: "Campsite"

                ConversationScreen(
                    vm = vm,
                    reservation = reservation,
                    campsiteName = campsiteName,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable(BottomTab.Profile.name) {
            ProfileScreen(
                profile = currentProfile,
                onPublishCampsite = {
                    navController.navigate(Routes.CAMPSITE_REGISTRATION)
                },
                onManageCampsites = {
                    navController.navigate(Routes.OWNER_CAMPSITES)
                },
                onRegisterLottery = {
                    navController.navigate(Routes.LOTTERY_REGISTER)
                },
                onEditProfilePicture = {
                    navController.navigate(Routes.PROFILE_PICTURE)
                },
                onEditPersonalInformation = {
                    navController.navigate(Routes.PERSONAL_INFORMATION)
                },
                onEditAccessibility = {
                    navController.navigate(Routes.ACCESSIBILITY)
                },
                onSaveProfile = {
                    // Individual edits already save immediately.
                },
                onDeleteProfile = {
                    userViewModel.setProfileDeleted(deleted = true) { result ->
                        result.onSuccess {
                            onSignedOutToWelcome()
                        }
                    }
                }
            )
        }

        composable(Routes.PROFILE_PICTURE) {
            var isSavingPhoto by remember {
                mutableStateOf(false)
            }
            var photoErrorMessage by remember {
                mutableStateOf<String?>(null)
            }

            val onPhotoSaved: (Result<*>) -> Unit = { result ->
                isSavingPhoto = false
                result
                    .onSuccess {
                        navController.popBackStack()
                    }
                    .onFailure { error ->
                        photoErrorMessage = error.localizedMessage
                            ?: "Couldn't upload your photo. Please try again."
                    }
            }

            ProfilePictureScreen(
                displayName = currentProfile?.name.orEmpty(),
                currentPhotoUrl = currentProfile?.photoUrl,
                isSaving = isSavingPhoto,
                errorMessage = photoErrorMessage,
                onBack = { navController.popBackStack() },
                onSave = { newPhotoUri ->
                    isSavingPhoto = true
                    photoErrorMessage = null
                    userViewModel.saveProfilePicture(
                        newPhotoUri,
                        onPhotoSaved
                    )
                },
                onSaveAdjusted = { jpegBytes ->
                    isSavingPhoto = true
                    photoErrorMessage = null
                    userViewModel.saveProfilePicture(
                        jpegBytes,
                        onPhotoSaved
                    )
                }
            )
        }

        composable(Routes.PERSONAL_INFORMATION) {
            PersonalInformationScreen(
                initialInfo = currentPersonalInfo,
                onBack = { navController.popBackStack() },
                onSave = { updatedInfo ->
                    userViewModel.updateContactInfo(
                        name = updatedInfo.name,
                        email = updatedInfo.email,
                        phone = updatedInfo.phone
                    ) { result ->
                        result.onSuccess {
                            navController.popBackStack()
                        }
                    }
                }
            )
        }

        composable(Routes.ACCESSIBILITY) {
            AccessibilityScreen(
                notificationsEnabled =
                    currentProfile?.notificationsEnabled ?: true,
                onNotificationsChange = { enabled ->
                    userViewModel.setNotificationsEnabled(enabled)
                },
                onBack = {
                    if (navController.previousBackStackEntry != null) {
                        navController.popBackStack()
                    }
                }
            )
        }
    }
}