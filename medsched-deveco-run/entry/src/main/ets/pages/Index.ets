import { Patient } from './Patient';

@Entry
@Component
struct Index {
  build() {
    Stack() {
      Patient();
    }
    .width('100%')
    .height('100%')
    .backgroundColor('#edf4ff');
  }
}
