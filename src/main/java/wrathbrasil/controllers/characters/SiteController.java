//package wrathbrasil.controllers.characters;
//
//import jakarta.servlet.http.HttpServletRequest;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ResponseEntity;
//import org.springframework.web.bind.annotation.*;
//import wrathbrasil.domain.auth.Account;
//import wrathbrasil.domain.auth.AccountWrathBrasil;
//import wrathbrasil.domain.authPanda.AccountPanda;
//import wrathbrasil.dto.ErrorResponse;
//import wrathbrasil.dto.HeroStatsResponse;
//import wrathbrasil.dto.RegisterRequest;
//import wrathbrasil.dto.SuccessResponse;
//import wrathbrasil.repositories.exeptions.RegraNegocioException;
//import wrathbrasil.services.auth.AccountWrathBrasilService;
//import wrathbrasil.services.auth.AzerothSoapService;
//import wrathbrasil.services.authPanda.AuthPandaService;
//import wrathbrasil.services.characters.PlayerCharacterService;
//
//@RestController
//@RequestMapping("/site")
//public class SiteController {
//
//    @Autowired
//    private PlayerCharacterService characterService;
//
//    @Autowired
//    AccountWrathBrasilService service;
//
//    @Autowired
//    AuthPandaService authPandaService;
//
//    @Autowired
//    AzerothSoapService azerothService;
//
//    @GetMapping("/wotlk/hero-stats")
//    public ResponseEntity<HeroStatsResponse> heroStatsLk(
//            @RequestParam(required = false) String captchaToken) {
//        return ResponseEntity.ok(characterService.getHeroStats(captchaToken));
//    }
//
//    @PostMapping("/wotlk/register")
//    public ResponseEntity<?> register(@RequestBody RegisterRequest request) {
//        try {
//            AccountWrathBrasil created = service.createPendingAccount(request);
//            return ResponseEntity.status(HttpStatus.CREATED).body(created);
//        } catch (RegraNegocioException e) {
//            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
//                    .body(new ErrorResponse(e.getMessage()) {
//                    });
//        } catch (Exception e) {
//            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
//                    .body(new ErrorResponse("Erro inesperado: " + e.getMessage()));
//        }
//    }
//
//    @GetMapping("/wotlk/confirm")
//    public ResponseEntity<?> confirm(@RequestParam("token") String token) {
//        try {
//            String message = service.confirmAccount(token);
//            azerothService.executeCommand("svipreload");
//            return ResponseEntity.ok(new SuccessResponse(message));
//        } catch (Exception e) {
//            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
//                    .body(new ErrorResponse(e.getMessage()) {
//                    });
//        }
//    }
//
//    @GetMapping("/mop/hero-stats")
//    public ResponseEntity<HeroStatsResponse> heroStatsPanda(
//            @RequestParam(required = false) String captchaToken) {
//        return ResponseEntity.ok(characterService.getHeroStatsPanda(captchaToken));
//    }
//
//
//    private String getClientIp(HttpServletRequest request) {
//        String ip = request.getHeader("X-Forwarded-For");
//        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
//            ip = request.getHeader("X-Real-IP");
//        }
//        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
//            ip = request.getRemoteAddr();
//        }
//        if (ip != null && ip.contains(",")) {
//            ip = ip.split(",")[0].trim();
//        }
//        return ip;
//    }
//
//    @PostMapping("/mop/register")
//    public ResponseEntity<?> registerMop(@RequestBody RegisterRequest request, HttpServletRequest httpRequest) {
//        try {
//            AccountPanda created = authPandaService.register(request, getClientIp(httpRequest));
//            return ResponseEntity.status(HttpStatus.CREATED).body(created);
//        } catch (RegraNegocioException e) {
//            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
//                    .body(new ErrorResponse(e.getMessage()) {
//                    });
//        } catch (Exception e) {
//            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
//                    .body(new ErrorResponse("Erro inesperado: " + e.getMessage()));
//        }
//    }
//}