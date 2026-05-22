import { ApiClient } from '../common/ApiClient';
import { AppointmentDto, CreateAppointmentRequestDto, CreateReturnVisitRequestDto, ExamOrderDto, LoginRequest, LoginResponse, PatientRegisterRequestDto, QueueSnapshotDto, ReturnVisitRequestDto } from '../common/Models';
import { LocationService } from '../common/LocationService';
import { QueueEventMessage, QueueWsClient } from '../common/QueueWsClient';
import common from '@ohos.app.ability.common';
import promptAction from '@ohos.promptAction';

@Component
export struct Patient {
  private api: ApiClient = new ApiClient();
  private locationService: LocationService = new LocationService();
  private queueWs: QueueWsClient = new QueueWsClient();
  private pollTimer: number = -1;
  private backendEnsureTask: Promise<void> | null = null;

  private readonly hospitalLat: number = 31.2304;
  private readonly hospitalLng: number = 121.4737;
  private readonly hospitalRadiusKm: number = 3.0;
  private readonly recentRecordLimit: number = 4;

  @State private baseUrl: string = 'http://172.20.10.6:8080';
  @State private backendReady: boolean = false;
  @State private backendDetecting: boolean = false;
  @State private backendStatus: string = '等待自动检测';
  @State private username: string = '';
  @State private password: string = '';
  @State private registerName: string = '';
  @State private registerPhone: string = '';
  @State private token: string = '';
  @State private realtimeOnline: boolean = false;
  @State private authTab: 'LOGIN' | 'REGISTER' = 'LOGIN';

  @State private doctorId: string = '1';
  @State private visitDate: string = '';
  @State private latitude: string = '31.231000';
  @State private longitude: string = '121.474000';
  @State private locationStatus: string = '待校验';
  @State private locationSource: string = '手动输入';

  @State private returnExamOrderId: string = '';
  @State private returnDoctorId: string = '1';

  @State private currentCalled: AppointmentDto | null = null;
  @State private waitingQueue: AppointmentDto[] = [];
  @State private appointments: AppointmentDto[] = [];
  @State private exams: ExamOrderDto[] = [];
  @State private returnRequests: ReturnVisitRequestDto[] = [];
  @State private output: string = '';

  aboutToAppear(): void {
    this.visitDate = this.today();
    this.syncClient();
    this.refreshLocationAssessment();
    this.prepareBackend();
  }

  aboutToDisappear(): void {
    this.stopRealtimeSync();
  }

  build() {
    if (!this.token) {
      this.loginScreen();
    } else {
      this.workspaceScreen();
    }
  }

  @Builder
  private loginScreen() {
    Scroll() {
      Column({ space: 14 }) {
        this.loginHeroCard();
        this.loginFormCard();
      }
      .width('100%')
      .padding({ left: 18, right: 18, top: 34, bottom: 28 });
    }
    .scrollBar(BarState.Off)
    .width('100%')
    .height('100%')
    .backgroundColor('#edf4ff');
  }

  @Builder
  private workspaceScreen() {
    Scroll() {
      Column({ space: 12 }) {
        Row() {
          Text('患者端')
            .layoutWeight(1)
            .fontSize(22)
            .fontWeight(FontWeight.Bold)
            .fontColor('#102733')

          Button('退出登录')
            .onClick(() => this.logout())
            .height(34)
            .backgroundColor('#102733')
        }
        .width('100%')

        this.sectionTitle('挂号与位置验证')
        if (this.output) {
          this.outputCard(this.output)
        }
        this.infoCard(`院区中心：${this.hospitalLat.toFixed(4)}, ${this.hospitalLng.toFixed(4)}\n校验半径：${this.hospitalRadiusKm.toFixed(1)} km\n当前判断：${this.locationStatus}`)
        Row({ space: 8 }) {
          this.metricCard('距离医院', this.distanceText(), '基于当前经纬度预估', '#fff7ed')
          this.metricCard('定位来源', this.locationSource, '支持系统定位', '#f0fdf4')
        }
        .width('100%')
        this.statusStrip(
          this.currentDistanceKm() >= 0 && this.currentDistanceKm() <= this.hospitalRadiusKm ? '#dcfce7' : '#fee2e2',
          this.currentDistanceKm() >= 0 && this.currentDistanceKm() <= this.hospitalRadiusKm ? '#166534' : '#991b1b',
          this.currentDistanceKm() >= 0 && this.currentDistanceKm() <= this.hospitalRadiusKm ? '当前位置可提交挂号。' : '当前位置超出院区范围。'
        )
        Row({ space: 8 }) {
          TextInput({ text: this.doctorId, placeholder: '医生 ID' })
            .onChange((value: string) => this.doctorId = value)
            .layoutWeight(1)
            .height(42)

          TextInput({ text: this.visitDate, placeholder: '就诊日期 YYYY-MM-DD' })
            .onChange((value: string) => this.visitDate = value)
            .layoutWeight(1)
            .height(42)
        }
        Row({ space: 8 }) {
          TextInput({ text: this.latitude, placeholder: '纬度' })
            .onChange((value: string) => {
              this.latitude = value;
              this.locationSource = '手动输入';
              this.refreshLocationAssessment();
            })
            .layoutWeight(1)
            .height(42)

          TextInput({ text: this.longitude, placeholder: '经度' })
            .onChange((value: string) => {
              this.longitude = value;
              this.locationSource = '手动输入';
              this.refreshLocationAssessment();
            })
            .layoutWeight(1)
            .height(42)
        }
        Row({ space: 8 }) {
          Button('读取定位')
            .onClick(() => this.fillLocationFromSystem())
            .layoutWeight(1)
            .height(40)

          Button('提交挂号')
            .onClick(() => this.createAppointment())
            .layoutWeight(1)
            .height(40)
        }

        this.sectionTitle('候诊队列')
        Row({ space: 8 }) {
          this.metricCard('待诊总数', String(this.waitingQueue.length), '当前医生当日队列', '#ffffff')
          this.metricCard('初诊待诊', String(this.waitingInitialCount()), '普通候诊', '#ffffff')
          this.metricCard('回诊待诊', String(this.waitingReturnCount()), '复诊候诊', '#ffffff')
        }
        .width('100%')
        Row({ space: 8 }) {
          Button('刷新队列')
            .onClick(() => this.loadQueue())
            .layoutWeight(1)
            .height(40)

          Button('刷新全部')
            .onClick(() => this.refreshAll())
            .layoutWeight(1)
            .height(40)
        }

        if (this.currentCalled) {
          this.dataCard(
            `当前叫号：#${this.currentCalled.id} ${this.typeText(this.currentCalled.type)} ${this.currentCalled.patientName}`,
            `医生：${this.currentCalled.doctorName} | 排号：${this.currentCalled.queueNumber} | 状态：${this.queueStatusText(this.currentCalled.status)}`
          )
        } else {
          this.emptyCard('当前暂无叫号')
        }

        Column({ space: 8 }) {
          if (this.waitingQueue.length === 0) {
            this.emptyCard('暂无待诊队列')
          } else {
            ForEach(this.waitingQueue, (item: AppointmentDto) => {
              this.dataCard(
                `#${item.id} ${this.typeText(item.type)} ${item.patientName}`,
                `排号：${item.queueNumber} | 状态：${this.queueStatusText(item.status)} | 创建：${this.formatDateTime(item.createdAt)}`
              )
            }, (item: AppointmentDto) => item.id.toString())
          }
        }
        .width('100%')

        this.sectionTitle('我的就诊')
        Column({ space: 8 }) {
          if (this.appointments.length === 0) {
            this.emptyCard('暂无就诊记录')
          } else {
            ForEach(this.visibleAppointments(), (item: AppointmentDto) => {
              this.dataCard(
                `#${item.id} ${this.typeText(item.type)} ${this.queueStatusText(item.status)}`,
                `医生：${item.doctorName} | 日期：${item.visitDate} | 排号：${item.queueNumber}\n创建：${this.formatDateTime(item.createdAt)} | 叫号：${this.formatDateTime(item.calledAt)} | 完成：${this.formatDateTime(item.completedAt)}`
              )
            }, (item: AppointmentDto) => item.id.toString())
          }
        }
        .width('100%')

        this.sectionTitle('检查单')
        Button('刷新检查单')
          .onClick(() => this.loadExams())
          .width('100%')
          .height(40)
        Column({ space: 8 }) {
          if (this.exams.length === 0) {
            this.emptyCard('暂无检查单')
          } else {
            ForEach(this.visibleExams(), (exam: ExamOrderDto) => {
              this.examCard(exam)
            }, (exam: ExamOrderDto) => exam.id.toString())
          }
        }
        .width('100%')

        this.sectionTitle('回诊申请')
        Row({ space: 8 }) {
          this.metricCard('检查已完成', String(this.finishedExamCount()), '可用于回诊申请', '#ffffff')
          this.metricCard('回诊待审批', String(this.pendingReturnCount()), '等待医生处理', '#ffffff')
          this.metricCard('回诊已通过', String(this.approvedReturnCount()), '已进入回诊队列', '#ffffff')
        }
        .width('100%')
        Row({ space: 8 }) {
          TextInput({ text: this.returnExamOrderId, placeholder: '检查单 ID' })
            .onChange((value: string) => this.returnExamOrderId = value)
            .layoutWeight(1)
            .height(42)

          TextInput({ text: this.returnDoctorId, placeholder: '医生 ID' })
            .onChange((value: string) => this.returnDoctorId = value)
            .layoutWeight(1)
            .height(42)
        }
        Row({ space: 8 }) {
          Button('提交回诊申请')
            .onClick(() => this.applyReturnVisit())
            .layoutWeight(1)
            .height(40)

          Button('刷新回诊记录')
            .onClick(() => this.loadReturnRequests())
            .layoutWeight(1)
            .height(40)
        }
        Column({ space: 8 }) {
          if (this.returnRequests.length === 0) {
            this.emptyCard('暂无回诊申请记录')
          } else {
            ForEach(this.returnRequests, (item: ReturnVisitRequestDto) => {
              this.dataCard(
                `#${item.id} ${this.returnStatusText(item.status)}`,
                `医生：${item.doctorName} | 检查单：${item.examOrderId} | 创建：${this.formatDateTime(item.createdAt)}${item.rejectReason ? ' | 原因：' + item.rejectReason : ''}`
              )
            }, (item: ReturnVisitRequestDto) => item.id.toString())
          }
        }
        .width('100%')

      }
      .width('100%')
      .padding({ left: 16, right: 16, top: 16, bottom: 96 })
    }
    .width('100%')
    .height('100%')
    .backgroundColor('#edf4ff')
  }

  @Builder
  private loginHeroCard() {
    Column({ space: 18 }) {
      Row({ space: 14 }) {
        Stack({ alignContent: Alignment.Center }) {
          Text('医')
            .fontSize(26)
            .fontWeight(FontWeight.Bold)
            .fontColor('#0f4da0');
        }
        .width(58)
        .height(58)
        .backgroundColor('#ffdd57')
        .borderRadius(29);

        Column({ space: 6 }) {
          Text('医院门诊服务')
            .fontSize(25)
            .fontWeight(FontWeight.Bold)
            .fontColor('#ffffff');

          Text('挂号、候诊、检查、复诊')
            .fontSize(14)
            .fontColor('#d6e8ff');
        }
        .alignItems(HorizontalAlign.Start)
        .layoutWeight(1);
      }
      .width('100%')
      .alignItems(VerticalAlign.Center);

      Row({ space: 12 }) {
        this.heroStatusItem('今日门诊', '开放', '线上预约');
        this.heroStatusItem('定位校验', '开启', '到院验证');
        this.heroStatusItem('候诊同步', '待连', '登录后开启');
      }
      .width('100%');
    }
    .width('100%')
    .padding({ left: 18, right: 18, top: 18, bottom: 18 })
    .backgroundColor('#236bbf')
    .borderRadius(30);
  }

  @Builder
  private heroStatusItem(title: string, value: string, detail: string) {
    Column({ space: 6 }) {
      Text(title)
        .width('100%')
        .fontSize(13)
        .fontColor('#c9dfff');

      Text(value)
        .width('100%')
        .fontSize(20)
        .fontWeight(FontWeight.Bold)
        .fontColor('#ffffff');

      Text(detail)
        .width('100%')
        .fontSize(11)
        .fontColor('#d6e8ff');
    }
    .layoutWeight(1)
    .padding({ left: 14, right: 14, top: 14, bottom: 14 })
    .backgroundColor('#165fb8')
    .borderRadius(22)
    .alignItems(HorizontalAlign.Start);
  }

  @Builder
  private loginFormCard() {
    Column({ space: 14 }) {
      Row({ space: 10 }) {
        this.authTabButton('登录', this.authTab === 'LOGIN', () => {
          this.authTab = 'LOGIN';
        });
        this.authTabButton('注册', this.authTab === 'REGISTER', () => {
          this.authTab = 'REGISTER';
        });
      }
      .width('100%');

      Text(this.authTab === 'LOGIN' ? '患者登录' : '患者注册')
        .width('100%')
        .textAlign(TextAlign.Center)
        .fontSize(22)
        .fontWeight(FontWeight.Bold)
        .fontColor('#14283c');

      Text(this.authTab === 'LOGIN'
        ? '请输入登录患者账号，再办理挂号、候诊、检查与复诊业务。'
        : '创建患者账号后即可登录并办理挂号、候诊、检查与复诊业务。')
        .width('100%')
        .fontSize(13)
        .textAlign(TextAlign.Center)
        .fontColor('#7f8ea3')
        .lineHeight(20);

      this.authInputField(
        this.authTab === 'LOGIN' ? '请输入患者账号' : '请输入注册账号',
        this.username,
        (value: string) => this.username = value
      );

      if (this.authTab === 'REGISTER') {
        this.authInputField(
          '请输入患者姓名',
          this.registerName,
          (value: string) => this.registerName = value
        );

        this.authInputField(
          '请输入手机号',
          this.registerPhone,
          (value: string) => this.registerPhone = value
        );
      }

      this.passwordInputField(
        this.authTab === 'LOGIN' ? '请输入密码' : '请设置登录密码',
        this.password,
        (value: string) => this.password = value
      );

      Button(this.authTab === 'LOGIN' ? '登录并进入挂号服务' : '注册患者账号')
        .onClick(() => {
          if (this.authTab === 'LOGIN') {
            void this.login();
          } else {
            void this.register();
          }
        })
        .width('100%')
        .height(54)
        .fontSize(17)
        .fontWeight(FontWeight.Bold)
        .backgroundColor('#2a7ddd')
        .borderRadius(18);

      Button(this.authTab === 'LOGIN' ? '没有账号，去注册' : '已有账号，去登录')
        .onClick(() => {
          this.authTab = this.authTab === 'LOGIN' ? 'REGISTER' : 'LOGIN';
        })
        .width('100%')
        .height(50)
        .fontSize(15)
        .fontWeight(FontWeight.Medium)
        .fontColor('#2f6db9')
        .backgroundColor('#e9f1fb')
        .borderRadius(18);

      Row({ space: 10 }) {
        this.loginInfoCard('同步状态', this.realtimeOnline ? '在线' : '离线');
        this.loginInfoCard('就诊提醒', '确认日期与定位');
      }
      .width('100%');
    }
    .width('100%')
    .padding({ left: 16, right: 16, top: 16, bottom: 18 })
    .backgroundColor('#fffdfb')
    .borderRadius(28);
  }

  @Builder
  private authTabButton(label: string, active: boolean, action: () => void) {
    Button(label)
      .onClick(action)
      .layoutWeight(1)
      .height(48)
      .fontSize(17)
      .fontWeight(FontWeight.Bold)
      .fontColor(active ? '#ffffff' : '#2f6db9')
      .backgroundColor(active ? '#2a7ddd' : '#e9f1fb')
      .borderRadius(24);
  }

  @Builder
  private loginInfoCard(title: string, detail: string) {
    Column({ space: 4 }) {
      Text(title)
        .width('100%')
        .fontSize(15)
        .fontWeight(FontWeight.Bold)
        .fontColor('#1e293b');

      Text(detail)
        .width('100%')
        .fontSize(12)
        .lineHeight(18)
        .fontColor('#6b7b90');
    }
    .layoutWeight(1)
    .padding({ left: 14, right: 14, top: 14, bottom: 14 })
    .backgroundColor('#f6f9fe')
    .borderRadius(18)
    .alignItems(HorizontalAlign.Start);
  }

  @Builder
  private authInputField(placeholder: string, value: string, onChange: (value: string) => void) {
    TextInput({
      text: value,
      placeholder
    })
      .onChange(onChange)
      .width('100%')
      .height(54)
      .fontSize(17)
      .placeholderColor('#9caabc')
      .backgroundColor('#f6f8fc')
      .borderRadius(18)
      .padding({ left: 18, right: 18 });
  }

  @Builder
  private passwordInputField(placeholder: string, value: string, onChange: (value: string) => void) {
    TextInput({
      text: value,
      placeholder
    })
      .onChange(onChange)
      .type(InputType.Password)
      .width('100%')
      .height(54)
      .fontSize(17)
      .placeholderColor('#9caabc')
      .backgroundColor('#f6f8fc')
      .borderRadius(18)
      .padding({ left: 18, right: 18 });
  }

  @Builder
  private panelTitle(text: string) {
    Text(text)
      .fontSize(22)
      .fontWeight(FontWeight.Bold)
      .width('100%')
      .fontColor('#102733')
  }

  @Builder
  private sectionTitle(text: string) {
    Text(text)
      .fontSize(18)
      .fontWeight(FontWeight.Medium)
      .width('100%')
      .margin({ top: 4 })
      .fontColor('#102733')
  }

  @Builder
  private infoCard(text: string) {
    Text(text)
      .width('100%')
      .padding(12)
      .backgroundColor('#ffffff')
      .borderRadius(12)
      .fontSize(13)
      .fontColor('#334155')
  }

  @Builder
  private emptyCard(text: string) {
    Text(text)
      .width('100%')
      .padding(12)
      .backgroundColor('#ffffff')
      .borderRadius(12)
      .fontSize(13)
      .fontColor('#64748b')
  }

  @Builder
  private dataCard(title: string, detail: string) {
    Column({ space: 6 }) {
      Text(title)
        .width('100%')
        .fontSize(14)
        .fontWeight(FontWeight.Medium)
        .fontColor('#102733')

      Text(detail)
        .width('100%')
        .fontSize(12)
        .fontColor('#475569')
    }
    .width('100%')
    .padding(12)
    .backgroundColor('#ffffff')
    .borderRadius(12)
  }

  @Builder
  private metricCard(title: string, value: string, detail: string, background: string) {
    Column({ space: 6 }) {
      Text(title)
        .width('100%')
        .fontSize(12)
        .fontColor('#64748b')

      Text(value)
        .width('100%')
        .fontSize(15)
        .fontWeight(FontWeight.Bold)
        .fontColor('#102733')
        .maxLines(2)

      Text(detail)
        .width('100%')
        .fontSize(11)
        .fontColor('#475569')
        .maxLines(2)
    }
    .layoutWeight(1)
    .padding(12)
    .backgroundColor(background)
    .borderRadius(12)
  }

  @Builder
  private statusStrip(background: string, color: string, text: string) {
    Text(text)
      .width('100%')
      .padding({ left: 12, right: 12, top: 10, bottom: 10 })
      .backgroundColor(background)
      .borderRadius(12)
      .fontSize(12)
      .fontColor(color)
  }

  @Builder
  private outputCard(text: string) {
    Text(text)
      .width('100%')
      .padding(12)
      .backgroundColor('#dbeafe')
      .borderRadius(12)
      .fontSize(12)
      .fontColor('#0f172a')
  }

  private backendStatusText(): string {
    if (this.backendDetecting) {
      return `后端连接：${this.backendStatus}\n登录后实时同步会自动开启`;
    }
    if (this.backendReady) {
      return `后端连接：${this.backendStatus}\n登录、刷新和提交业务都会直连已匹配服务`;
    }
    return `后端连接：${this.backendStatus}\n登录、刷新和业务操作时会自动重新检测`;
  }

  private backendConnectionLabel(): string {
    if (this.backendDetecting) {
      return '检测中';
    }
    return this.backendReady ? '已自动连接' : '待重试';
  }

  private prepareBackend(): void {
    this.ensureBackendReady().catch(() => {
    });
  }

  private syncClient(): void {
    this.api.setBaseUrl(this.baseUrl);
    this.api.setToken(this.token);
  }

  private setOut(title: string, data: object | string): void {
    let message = title;
    if (typeof data === 'string') {
      message = data ? `${title}：${data}` : title;
      this.output = message;
      this.toast(message);
      return;
    }
    message = `${title}：操作完成`;
    this.output = message;
    this.toast(message);
  }

  private logout(): void {
    this.stopRealtimeSync();
    this.token = '';
    this.password = '';
    this.output = '';
  }

  private async ensureBackendReady(): Promise<void> {
    if (this.backendReady && this.baseUrl.trim()) {
      this.syncClient();
      return;
    }
    if (this.backendEnsureTask) {
      await this.backendEnsureTask;
      return;
    }

    const task = this.detectBackend();
    this.backendEnsureTask = task;
    try {
      await task;
    } finally {
      this.backendEnsureTask = null;
    }
  }

  private async detectBackend(): Promise<void> {
    this.backendDetecting = true;
    this.backendStatus = '正在自动检测后端服务';
    try {
      const detectedBaseUrl = await this.api.detectBaseUrl(this.baseUrl);
      this.baseUrl = detectedBaseUrl;
      this.backendReady = true;
      this.backendStatus = '后端已自动连接';
      this.syncClient();
    } catch {
      this.backendReady = false;
      this.backendStatus = '暂未检测到可用后端';
      throw new Error('未检测到可用后端，请确认 8080 服务已启动');
    } finally {
      this.backendDetecting = false;
    }
  }

  private refreshLocationAssessment(): void {
    const distance = this.currentDistanceKm();
    if (distance < 0) {
      this.locationStatus = '经纬度格式无效';
      return;
    }
    this.locationStatus = distance <= this.hospitalRadiusKm ? `预计通过（${distance.toFixed(2)} km）` : `超出范围（${distance.toFixed(2)} km）`;
  }

  private waitingInitialCount(): number {
    let count = 0;
    for (let i = 0; i < this.waitingQueue.length; i++) {
      if (this.waitingQueue[i].type === 'INITIAL') {
        count++;
      }
    }
    return count;
  }

  private waitingReturnCount(): number {
    let count = 0;
    for (let i = 0; i < this.waitingQueue.length; i++) {
      if (this.waitingQueue[i].type === 'RETURN') {
        count++;
      }
    }
    return count;
  }

  private finishedExamCount(): number {
    let count = 0;
    for (let i = 0; i < this.exams.length; i++) {
      if (this.exams[i].status === 'FINISHED') {
        count++;
      }
    }
    return count;
  }

  private pendingReturnCount(): number {
    let count = 0;
    for (let i = 0; i < this.returnRequests.length; i++) {
      if (this.returnRequests[i].status === 'PENDING') {
        count++;
      }
    }
    return count;
  }

  private approvedReturnCount(): number {
    let count = 0;
    for (let i = 0; i < this.returnRequests.length; i++) {
      if (this.returnRequests[i].status === 'APPROVED') {
        count++;
      }
    }
    return count;
  }

  private visibleAppointments(): AppointmentDto[] {
    const items = this.appointments.slice();
    items.sort((left: AppointmentDto, right: AppointmentDto) => this.compareRecordOrder(left.createdAt, right.createdAt, left.id, right.id));
    return items.slice(0, this.recentRecordLimit);
  }

  private visibleExams(): ExamOrderDto[] {
    const items = this.exams.slice();
    items.sort((left: ExamOrderDto, right: ExamOrderDto) => this.compareRecordOrder(left.createdAt, right.createdAt, left.id, right.id));
    return items.slice(0, this.recentRecordLimit);
  }

  private compareRecordOrder(leftCreatedAt?: string, rightCreatedAt?: string, leftId: number = 0, rightId: number = 0): number {
    const left = leftCreatedAt ?? '';
    const right = rightCreatedAt ?? '';
    if (left === right) {
      return rightId - leftId;
    }
    return right.localeCompare(left);
  }

  private currentDistanceKm(): number {
    const lat = Number(this.latitude);
    const lng = Number(this.longitude);
    if (Number.isNaN(lat) || Number.isNaN(lng)) {
      return -1;
    }
    return this.distanceInKm(lat, lng, this.hospitalLat, this.hospitalLng);
  }

  private distanceText(): string {
    const distance = this.currentDistanceKm();
    return distance < 0 ? '--' : `${distance.toFixed(2)} km`;
  }

  private distanceInKm(lat1: number, lon1: number, lat2: number, lon2: number): number {
    const earthRadiusKm = 6371.0;
    const dLat = (lat2 - lat1) * Math.PI / 180;
    const dLon = (lon2 - lon1) * Math.PI / 180;
    const a = Math.sin(dLat / 2) * Math.sin(dLat / 2) + Math.cos(lat1 * Math.PI / 180) * Math.cos(lat2 * Math.PI / 180) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
    const c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    return earthRadiusKm * c;
  }

  private typeText(type: string): string {
    return type === 'RETURN' ? '回诊' : '初诊';
  }

  private queueStatusText(status: string): string {
    switch (status) {
      case 'WAITING':
        return '待诊';
      case 'CALLED':
        return '已叫号';
      case 'COMPLETED':
        return '已完成';
      case 'CANCELLED':
        return '已取消';
      default:
        return status;
    }
  }

  private examStatusText(status: string): string {
    switch (status) {
      case 'CREATED':
        return '已开单';
      case 'FINISHED':
        return '已完成';
      default:
        return status;
    }
  }

  private returnStatusText(status: string): string {
    switch (status) {
      case 'PENDING':
        return '待审批';
      case 'APPROVED':
        return '已通过';
      case 'REJECTED':
        return '已拒绝';
      default:
        return status;
    }
  }

  private formatDateTime(value?: string): string {
    if (!value) {
      return '-';
    }
    return value.replace('T', ' ').slice(0, 19);
  }

  private today(): string {
    const now = new Date();
    const mm = String(now.getMonth() + 1).padStart(2, '0');
    const dd = String(now.getDate()).padStart(2, '0');
    return `${now.getFullYear()}-${mm}-${dd}`;
  }

  private ensurePositiveNumber(value: string, field: string): number {
    const parsed = Number(value);
    if (!Number.isFinite(parsed) || parsed <= 0) {
      throw new Error(`${field} 无效`);
    }
    return parsed;
  }

  private async login(): Promise<void> {
    try {
      await this.ensureBackendReady();
      this.syncClient();
      const request: LoginRequest = {
        username: this.username.trim(),
        password: this.password
      };
      const res = await this.api.postJson<LoginResponse>('/api/auth/login', request);
      if (res.role !== 'PATIENT') {
        throw new Error('当前账号不是患者角色');
      }
      this.token = res.token;
      this.syncClient();
      this.output = '';
      await this.startRealtimeSync();
      await this.refreshAll(true);
      this.toast('登录成功');
    } catch (err) {
      this.setOut('登录失败', (err as Error).message);
    }
  }

  private async register(): Promise<void> {
    try {
      await this.ensureBackendReady();
      this.syncClient();
      const payload: PatientRegisterRequestDto = {
        name: this.registerName.trim(),
        username: this.username.trim(),
        password: this.password.trim(),
        phone: this.registerPhone.trim()
      };
      this.validateRegisterPayload(payload);
      const res = await this.api.postJson<LoginResponse>('/api/auth/register', payload);
      this.token = res.token;
      this.api.setToken(res.token);
      this.syncClient();
      this.output = '';
      await this.startRealtimeSync();
      await this.refreshAll(true);
      this.authTab = 'LOGIN';
      this.toast('注册成功');
    } catch (err) {
      this.setOut('注册失败', (err as Error).message);
    }
  }

  private async startRealtimeSync(): Promise<void> {
    this.stopRealtimeSync();
    try {
      await this.ensureBackendReady();
      await this.queueWs.connect(this.baseUrl, (msg: QueueEventMessage) => {
        void this.handleQueueEvent(msg);
      }, (online: boolean) => {
        this.realtimeOnline = online;
      });
    } catch {
      this.realtimeOnline = false;
    }
    this.pollTimer = setInterval(() => {
      if (this.token) {
        void this.loadQueue(true);
      }
    }, 8000) as number;
  }

  private stopRealtimeSync(): void {
    this.queueWs.disconnect();
    this.realtimeOnline = false;
    if (this.pollTimer !== -1) {
      clearInterval(this.pollTimer);
      this.pollTimer = -1;
    }
  }

  private async handleQueueEvent(msg: QueueEventMessage): Promise<void> {
    const currentDoctorId = Number(this.doctorId);
    const doctorMatched = !msg.doctorId || msg.doctorId === currentDoctorId;
    const dateMatched = !msg.visitDate || msg.visitDate === this.visitDate;
    if (!doctorMatched || !dateMatched) {
      return;
    }
    await this.loadQueue(true);
    await this.loadAppointments(true);
    await this.loadReturnRequests(true);
  }

  private async refreshAll(silent: boolean = false): Promise<void> {
    await this.loadQueue(silent);
    await this.loadAppointments(silent);
    await this.loadExams(silent);
    await this.loadReturnRequests(silent);
  }

  private async fillLocationFromSystem(): Promise<void> {
    try {
      const ctx = getContext(this) as common.UIAbilityContext;
      const point = await this.locationService.locate(ctx);
      this.latitude = point.latitude.toFixed(6);
      this.longitude = point.longitude.toFixed(6);
      this.locationSource = '系统定位';
      this.refreshLocationAssessment();
      this.toast('定位已更新');
    } catch (err) {
      this.applyDemoLocation();
      this.setOut('定位失败，已切换演示定位', (err as Error).message);
      this.toast('已自动切换为演示定位');
    }
  }

  private applyDemoLocation(): void {
    this.latitude = (this.hospitalLat + 0.0006).toFixed(6);
    this.longitude = (this.hospitalLng + 0.0005).toFixed(6);
    this.locationSource = '演示定位';
    this.refreshLocationAssessment();
  }

  private async createAppointment(): Promise<void> {
    try {
      await this.ensureBackendReady();
      this.syncClient();
      const payload: CreateAppointmentRequestDto = {
        doctorId: this.ensurePositiveNumber(this.doctorId, '医生 ID'),
        visitDate: this.visitDate,
        type: 'INITIAL',
        latitude: Number(this.latitude),
        longitude: Number(this.longitude)
      };
      await this.api.postJson<AppointmentDto>('/api/patient/appointments', payload);
      await this.refreshAll(true);
      this.toast('挂号成功');
    } catch (err) {
      this.setOut('挂号失败', (err as Error).message);
    }
  }

  private async loadQueue(silent: boolean = false): Promise<void> {
    try {
      await this.ensureBackendReady();
      this.syncClient();
      const res = await this.api.getJson<QueueSnapshotDto>(`/api/patient/queue?doctorId=${this.doctorId}&visitDate=${this.visitDate}`);
      this.currentCalled = res.currentCalled;
      this.waitingQueue = res.waiting ?? [];
      if (!silent) {
        this.toast('队列已更新');
      }
    } catch (err) {
      if (!silent) {
        this.setOut('加载队列失败', (err as Error).message);
      }
    }
  }

  private async loadAppointments(silent: boolean = false): Promise<void> {
    try {
      await this.ensureBackendReady();
      this.syncClient();
      const res = await this.api.getJson<AppointmentDto[]>('/api/patient/appointments');
      this.appointments = res ?? [];
    } catch (err) {
      if (!silent) {
        this.setOut('加载就诊记录失败', (err as Error).message);
      }
    }
  }

  private async loadExams(silent: boolean = false): Promise<void> {
    try {
      await this.ensureBackendReady();
      this.syncClient();
      const res = await this.api.getJson<ExamOrderDto[]>('/api/patient/exams');
      this.exams = res ?? [];
    } catch (err) {
      if (!silent) {
        this.setOut('加载检查单失败', (err as Error).message);
      }
    }
  }

  private async finishExam(examId: number): Promise<void> {
    try {
      await this.ensureBackendReady();
      this.syncClient();
      await this.api.postJson<ExamOrderDto>(`/api/patient/exams/${examId}/finish`);
      this.returnExamOrderId = String(examId);
      await this.hardRefreshAfterExamFinish();
      this.toast('检查已完成');
    } catch (err) {
      this.setOut('检查完成失败', (err as Error).message);
    }
  }

  private async hardRefreshAfterExamFinish(): Promise<void> {
    await this.refreshAll(true);
    await this.delayMs(250);
    await this.refreshAll(true);
  }

  private async applyReturnVisit(): Promise<void> {
    try {
      await this.ensureBackendReady();
      this.syncClient();
      const payload: CreateReturnVisitRequestDto = {
        examOrderId: this.ensurePositiveNumber(this.returnExamOrderId, '检查单 ID'),
        doctorId: this.ensurePositiveNumber(this.returnDoctorId, '医生 ID')
      };
      await this.api.postJson<ReturnVisitRequestDto>('/api/patient/return-requests', payload);
      await this.loadReturnRequests(true);
      this.toast('回诊申请已提交');
    } catch (err) {
      this.setOut('提交回诊申请失败', (err as Error).message);
    }
  }

  private async loadReturnRequests(silent: boolean = false): Promise<void> {
    try {
      await this.ensureBackendReady();
      this.syncClient();
      const res = await this.api.getJson<ReturnVisitRequestDto[]>('/api/patient/return-requests');
      this.returnRequests = res ?? [];
    } catch (err) {
      if (!silent) {
        this.setOut('加载回诊记录失败', (err as Error).message);
      }
    }
  }

  @Builder
  private examCard(exam: ExamOrderDto) {
    Column({ space: 8 }) {
      this.dataCard(
        `#${exam.id} ${exam.itemName}`,
        `状态：${this.examStatusText(exam.status)} | 就诊 ID：${exam.appointmentId}\n创建：${this.formatDateTime(exam.createdAt)} | 完成：${this.formatDateTime(exam.finishedAt)}`
      )
      if (exam.status === 'CREATED') {
        Button('标记检查完成')
          .onClick(() => this.finishExam(exam.id))
          .width('100%')
          .height(36)
      }
    }
    .width('100%')
  }

  private toast(message: string): void {
    promptAction.showToast({ message });
  }

  private delayMs(durationMs: number): Promise<void> {
    return new Promise<void>((resolve: () => void) => {
      setTimeout(() => resolve(), durationMs);
    });
  }

  private validateRegisterPayload(payload: PatientRegisterRequestDto): void {
    if (!payload.username) {
      throw new Error('请输入注册账号');
    }
    if (!payload.name) {
      throw new Error('请输入患者姓名');
    }
    if (!payload.phone) {
      throw new Error('请输入手机号');
    }
    if (!/^1\d{10}$/.test(payload.phone)) {
      throw new Error('手机号需为 11 位大陆手机号');
    }
    if (payload.username.length < 4) {
      throw new Error('注册账号至少 4 位');
    }
    if (payload.password.length < 3) {
      throw new Error('密码至少 3 位');
    }
  }
}
