export interface LoginResponse {
  token: string;
  role: string;
  displayName: string;
}

export interface LoginRequest {
  username: string;
  password: string;
}

export interface PatientRegisterRequestDto {
  name: string;
  username: string;
  password: string;
  phone: string;
}

export interface AppointmentDto {
  id: number;
  doctorId: number;
  doctorName: string;
  patientId: number;
  patientName: string;
  visitDate: string;
  type: 'INITIAL' | 'RETURN';
  status: 'WAITING' | 'CALLED' | 'COMPLETED' | 'CANCELLED';
  queueNumber: number;
  createdAt?: string;
  calledAt?: string;
  completedAt?: string;
}

export interface QueueSnapshotDto {
  currentCalled: AppointmentDto | null;
  waiting: AppointmentDto[];
}

export interface CreateAppointmentRequestDto {
  doctorId: number;
  visitDate: string;
  type: 'INITIAL' | 'RETURN';
  latitude: number;
  longitude: number;
}

export interface ExamOrderDto {
  id: number;
  appointmentId: number;
  itemName: string;
  status: 'CREATED' | 'FINISHED';
  createdAt?: string;
  finishedAt?: string;
}

export interface ReturnVisitRequestDto {
  id: number;
  patientId: number;
  patientName: string;
  doctorId: number;
  doctorName: string;
  examOrderId: number;
  status: 'PENDING' | 'APPROVED' | 'REJECTED';
  rejectReason?: string;
  createdAt?: string;
}

export interface CreateReturnVisitRequestDto {
  examOrderId: number;
  doctorId: number;
}

export interface DepartmentDto {
  id: number;
  name: string;
}

export interface DoctorDto {
  id: number;
  name: string;
  departmentId: number;
  departmentName: string;
}

export interface QueueStatsDto {
  date: string;
  waitingCount: number;
  calledCount: number;
  completedCount: number;
  initialCount: number;
  returnCount: number;
}

export interface SchedulingPolicyDto {
  initialWeight: number;
  returnWeight: number;
}

export interface SchedulingPolicyCompareDto {
  initialCount: number;
  returnCount: number;
  initialWeight: number;
  returnWeight: number;
  steps: number;
  fixedSequence: string[];
  dynamicSequence: string[];
  fixedInitialServed: number;
  fixedReturnServed: number;
  dynamicInitialServed: number;
  dynamicReturnServed: number;
}
