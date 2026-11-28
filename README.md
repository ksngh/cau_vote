# CAU VOTE

### (24.09.09~) **배포 중**
[**배포 주소**](https://www.caufencing.com) </br>
[**README**](https://slender-macrame-2b0.notion.site/CAUFENCING-README-1ab9e976ec6c800a8614c90e55ab1995?pvs=74)

> **중앙대학교 펜싱동아리 훈련 투표 및 장비 관리 사이트입니다.**  
> 1인 개발 프로젝트로, 현재 **50명 이상**이 사용 중입니다. 
> 정해진 시각에 투표가 열려 선착순으로 투표할 수 있습니다.
> 부원 관리와 칼, 마스크, 도복 등 펜싱 장비를 대여 및 반납할 수 있습니다.

---

### 로컬 테스트 서버

macOS에서는 JDK 21과 Docker Desktop이 설치된 상태에서 [start-local.command](./start-local.command)를 더블클릭하세요. Docker Desktop이 꺼져 있으면 자동으로 시작하고, 서버가 준비되면 브라우저에서 [로컬 투표 페이지](http://localhost:8080)를 엽니다. 처음 실행할 때는 이미지와 Gradle 의존성을 다운로드하므로 시간이 걸릴 수 있습니다.

터미널에서는 프로젝트 루트에서 다음 명령으로 시작합니다. 코드를 수정한 뒤에도 같은 명령으로 다시 빌드할 수 있습니다.

```sh
sh gradlew bootJar
docker compose -f compose.test.yml up -d --build
```

[로컬 투표 페이지](http://localhost:8080)에서 **로그인**을 누른 뒤 **일반 부원으로 로그인** 또는 **관리자로 로그인**을 선택하세요. 두 계정 모두 카카오 인증이나 회원가입 없이 사용할 수 있습니다. 관리자로 접속하면 메뉴에서 **관리자 메뉴 → 부원 관리**를 열 수 있습니다. 계정을 바꾸려면 로그아웃한 뒤 다시 선택하세요.

Spring 앱, MariaDB, Redis와 테스트용 로그인 서비스가 `cau-vote-test` 프로젝트로 실행됩니다. 앱은 이 컴퓨터의 8080 포트에서 접근할 수 있고, 테스트 데이터는 전용 MariaDB 볼륨에 저장됩니다. 아래 명령으로 종료해도 데이터는 유지됩니다.

```sh
docker compose -f compose.test.yml down
```

---

### 기술 스택
![Java](https://img.shields.io/badge/JAVA-007396?style=for-the-badge&logo=java&logoColor=white)
![Spring](https://img.shields.io/badge/Spring-6DB33F?style=for-the-badge&logo=Spring&logoColor=white)
![Spring Security](https://img.shields.io/badge/Spring%20Security-6DB33F?style=for-the-badge&logo=Spring%20Security&logoColor=white)
![JPA](https://img.shields.io/badge/JPA-007396?style=for-the-badge&logo=JPA&logoColor=white)
![MariaDB](https://img.shields.io/badge/mariaDB-003545?style=for-the-badge&logo=mariaDB&logoColor=white)
![Amazon EC2](https://img.shields.io/badge/amazon%20EC2-FF9900?style=for-the-badge&logo=amazon-ec2&logoColor=white)
![Docker](https://img.shields.io/badge/docker-2496ED?style=for-the-badge&logo=Docker&logoColor=white)
![Git](https://img.shields.io/badge/GIT-F05032?style=for-the-badge&logo=git&logoColor=white)
![Thymeleaf](https://img.shields.io/badge/thymeleaf-005F0F?style=for-the-badge&logo=thymeleaf&logoColor=white)
![Redis](https://img.shields.io/badge/redis-FF4438?style=for-the-badge&logo=redis&logoColor=white)

---






